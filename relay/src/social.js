// Znajomi dla Kerf Client: jeden obiekt User na gracza (klucz = UUID z Mojanga). Trzyma listę znajomych i zaproszenia,
// a o zmianach statusu daje znać obiektom znajomych bezpośrednio (RPC), bez żadnej wspólnej bazy.
import { DurableObject } from "cloudflare:workers";

export const NAME = /^[A-Za-z0-9_]{1,16}$/;
export const UUID = /^[0-9a-f]{32}$/;
/** Jedno połączenie z serwerem = najwyżej tyle wywołań innych obiektów, a darmowy plan dopuszcza 50 na żądanie. */
const MAX_FRIENDS = 40;
const MAX_SOCKETS = 5;
const MAX_BLOCKED = 200;
const MAX_PENDING = 50;
const MAX_MESSAGE = 512;
/** Najwyżej tyle wiadomości od jednego połączenia na sekundę; nadmiar ignorujemy. */
const MIN_GAP_MS = 150;
/** Wiadomość do znajomego: najwyżej jedna na tyle ms i tyle znaków. */
const MSG_GAP_MS = 700;
const MAX_TEXT = 200;

/** Nick -> UUID. W trybie testowym (bez Mojanga) UUID wynika z samego nicku. */
export async function lookup(env, name) {
	if (env.ALLOW_UNVERIFIED === "1") {
		return { id: fakeId(name), name };
	}

	try {
		// Mojang blokuje zapytania z Cloudflare: gdy jest pośrednik (PROFILE_URL), pytamy przez niego.
		const answer = env.PROFILE_URL
			? await fetch(`${env.PROFILE_URL}?name=${encodeURIComponent(name)}`, { headers: { "X-Key": env.PROXY_KEY ?? "" } })
			: await fetch(`https://api.mojang.com/users/profiles/minecraft/${encodeURIComponent(name)}`);
		if (answer.status !== 200) {
			return null;
		}

		const p = await answer.json();
		return UUID.test(p.id) && NAME.test(p.name) ? { id: p.id, name: p.name } : null;
	} catch {
		return null;
	}
}

export function fakeId(name) {
	return [...name.toLowerCase()].map((c) => c.charCodeAt(0).toString(16).padStart(2, "0")).join("").padEnd(32, "0").slice(0, 32);
}

export class User extends DurableObject {
	constructor(ctx, env) {
		super(ctx, env);
		this.env = env;
		this.ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
	}

	/** Wywołanie od Workera (nie od klienta): pokój party, w którym gracz jest zapisany. Zapis tylko przy zmianie. */
	async party(request) {
		const room = request.headers.get("X-Room") ?? "";
		if (!/^[0-9a-f]{32}$/.test(room)) {
			return new Response("bad request", { status: 400 });
		}

		const current = (await this.ctx.storage.get("party")) ?? null;
		if (current && current !== room && request.headers.get("X-Force") !== "1") {
			return Response.json({ room: current });
		}

		if (current !== room) {
			await this.ctx.storage.put("party", room);
		}

		return Response.json({ room: null });
	}

	async fetch(request) {
		if (new URL(request.url).pathname === "/party") {
			return this.party(request);
		}

		const id = request.headers.get("X-Uuid");
		const name = request.headers.get("X-Player");
		if (!UUID.test(id ?? "") || !NAME.test(name ?? "")) {
			return new Response("bad request", { status: 400 });
		}

		if (this.ctx.getWebSockets().length >= MAX_SOCKETS) {
			return new Response("too many connections", { status: 429 });
		}

		const pair = new WebSocketPair();
		const [client, server] = Object.values(pair);
		const first = this.ctx.getWebSockets().length === 0;
		this.ctx.acceptWebSocket(server);
		server.serializeAttachment({ last: {} });
		// Adres serwera z poprzedniej sesji nie może wyjść do znajomych, zanim klient wyśle aktualny
		// (gdy gra już działa w innym oknie, jego adres zostaje).
		await this.ctx.storage.put(first ? { me: id, name, server: "" } : { me: id, name });
		await this.announce();
		await this.push();
		return new Response(null, { status: 101, webSocket: client });
	}

	async load() {
		const s = await this.ctx.storage.get(["friends", "in", "out", "pres", "server", "name", "me", "show", "blocked"]);
		return {
			friends: s.get("friends") ?? {},
			in: s.get("in") ?? {},
			out: s.get("out") ?? {},
			pres: s.get("pres") ?? {},
			blocked: s.get("blocked") ?? [],
			server: s.get("server") ?? "",
			name: s.get("name") ?? "",
			me: s.get("me") ?? "",
			show: s.get("show") ?? false,
		};
	}

	/** Zmiana listy: świeży odczyt i zapis bez żadnego oczekiwania na inne obiekty pomiędzy, żeby nic nie zgubić. */
	async mutate(fn) {
		const s = await this.load();
		const keys = ["friends", "in", "out", "pres", "blocked"];
		const before = keys.map((k) => JSON.stringify(s[k]));
		const result = fn(s);
		// Zapisujemy tylko to, co się zmieniło: wiersze zapisu to limit darmowego planu.
		const changed = {};
		keys.forEach((k, i) => {
			if (JSON.stringify(s[k]) !== before[i]) {
				changed[k] = s[k];
			}
		});
		if (Object.keys(changed).length > 0) {
			await this.ctx.storage.put(changed);
		}

		return result;
	}

	online() {
		return this.ctx.getWebSockets().length > 0;
	}

	peer(uuid) {
		return this.env.USER.get(this.env.USER.idFromName(uuid));
	}

	statusOf(s, online = this.online()) {
		return { name: s.name, on: online, s: s.show && online ? s.server : "" };
	}

	/** Mój status dla znajomego; odpowiedź to jego status, więc jedno wywołanie robi wymianę w obie strony. */
	async status() {
		return this.statusOf(await this.load());
	}

	async announce(online = this.online()) {
		const s = await this.load();
		const status = this.statusOf(s, online);
		const got = await Promise.all(Object.keys(s.friends).map(async (u) => [u, await this.peer(u).presence(s.me, status).catch(() => undefined)]));
		await this.mutate((f) => {
			for (const [u, st] of got) {
				// null = druga strona nie ma mnie na liście (np. nie dotarło "answered"): usuwamy jednostronną znajomość.
				if (st === null && f.friends[u]) {
					delete f.friends[u];
					delete f.pres[u];
				} else if (st && f.friends[u]) {
					f.pres[u] = st;
					f.friends[u] = st.name || f.friends[u];
				}
			}
		});
		await this.push();
	}

	// --- Wywołania od obiektów innych graczy ---

	async presence(uuid, status) {
		const mine = await this.mutate((s) => {
			if (!s.friends[uuid]) {
				return null;
			}

			s.pres[uuid] = status;
			s.friends[uuid] = status.name || s.friends[uuid];
			return this.statusOf(s);
		});
		if (mine) {
			await this.push();
		}

		return mine;
	}

	/** Ktoś prosi mnie o znajomość; jeśli sam go zapraszałem, od razu zostajemy znajomymi. */
	async request(uuid, name) {
		const result = await this.mutate((s) => {
			if (s.friends[uuid]) {
				return "friends";
			}

			if (s.out[uuid]) {
				delete s.out[uuid];
				s.friends[uuid] = name;
				return "friends";
			}

			// Zablokowany nadawca dostaje "sent" jak każdy, ale nic u mnie nie ląduje.
			if (s.blocked.includes(uuid)) {
				return "sent";
			}

			if (Object.keys(s.in).length >= MAX_PENDING && !s.in[uuid]) {
				return "full";
			}

			s.in[uuid] = name;
			return "sent";
		});
		await this.push();
		return result;
	}

	/** Druga strona przyjęła moje zaproszenie (ok) albo usunęła mnie z listy. */
	async answered(uuid, name, ok) {
		const had = await this.mutate((s) => {
			const wasOut = s.out[uuid] !== undefined;
			delete s.out[uuid];
			delete s.in[uuid];
			if (ok && wasOut) {
				s.friends[uuid] = name;
			} else if (!ok) {
				delete s.friends[uuid];
				delete s.pres[uuid];
			}

			return ok && wasOut;
		});
		if (had) {
			const s = await this.load();
			const st = await this.peer(uuid).presence(s.me, this.statusOf(s)).catch(() => null);
			if (st) {
				await this.mutate((f) => {
					f.pres[uuid] = st;
				});
			}
		}

		await this.push();
	}

	// --- Wiadomości od klienta ---

	async webSocketMessage(ws, message) {
		if (typeof message !== "string" || message.length > MAX_MESSAGE) {
			this.note(ws, "Wiadomość za długa");
			return;
		}

		const a = ws.deserializeAttachment();
		const now = Date.now();
		if (!a) {
			return;
		}

		let data;
		try {
			data = JSON.parse(message);
		} catch {
			return;
		}

		// Limit osobno dla każdego typu: seria różnych wiadomości (show + server tuż po połączeniu) nie może się wzajemnie wycinać.
		const type = String(data?.t);
		const chatty = type === "msg" || type === "shot" || type === "pinv";
		if (now - (a.last?.[type] ?? 0) < (chatty ? MSG_GAP_MS : MIN_GAP_MS)) {
			if (chatty) {
				this.note(ws, "Za szybko: wiadomość nie poszła");
			}

			return;
		}

		a.last = { ...a.last, [type]: now };
		ws.serializeAttachment(a);

		switch (data.t) {
			case "list":
				await this.push(ws);
				break;
			case "server": {
				const value = typeof data.s === "string" ? data.s.slice(0, 64) : "";
				if (value !== (await this.load()).server) {
					await this.ctx.storage.put("server", value);
					await this.announce();
				}

				break;
			}
			case "show":
				if (data.v === true !== (await this.load()).show) {
					await this.ctx.storage.put("show", data.v === true);
					await this.announce();
				}

				break;
			case "add":
				await this.add(ws, data.name);
				break;
			case "accept":
				await this.accept(data.u, ws);
				break;
			case "remove":
				await this.remove(data.u);
				break;
			case "msg":
				await this.message(ws, data.u, data.m);
				break;
			case "shot":
				await this.message(ws, data.u, data.f, "shot");
				break;
			case "pinv":
				// Zaproszenie do party: tekst wiadomości moda plus token pokoju, do którego zaproszony ma dołączyć.
				if (typeof data.room === "string" && /^[0-9a-f]{32}$/.test(data.room)) {
					await this.message(ws, data.u, data.m, "pinv", data.room);
				}

				break;
		}
	}

	async add(ws, name) {
		if (typeof name !== "string" || !NAME.test(name)) {
			return this.note(ws, "Zły nick");
		}

		const target = await lookup(this.env, name);
		if (!target) {
			return this.note(ws, "Nie ma takiego gracza");
		}

		// Decyzja i zapis w jednym kroku: wszystko, co niżej czeka na sieć, już jej nie zmienia.
		const verdict = await this.mutate((s) => {
			if (target.id === s.me) {
				return "To ty";
			}

			if (s.friends[target.id]) {
				return "Już jesteście znajomymi";
			}

			if (s.in[target.id]) {
				return "accept";
			}

			if (Object.keys(s.friends).length >= MAX_FRIENDS) {
				return "Lista znajomych jest pełna";
			}

			if (Object.keys(s.out).length >= MAX_PENDING) {
				return "Za dużo wysłanych zaproszeń";
			}

			// Zapraszając kogoś, zdejmuję z niego blokadę.
			s.blocked = s.blocked.filter((u) => u !== target.id);
			s.out[target.id] = target.name;
			return "send";
		});
		if (verdict === "accept") {
			return this.accept(target.id, ws);
		}

		if (verdict !== "send") {
			return this.note(ws, verdict);
		}

		const me = await this.load();
		const result = await this.peer(target.id).request(me.me, me.name);
		await this.mutate((s) => {
			if (result === "full") {
				delete s.out[target.id];
			} else if (result === "friends" && !s.friends[target.id]) {
				// Druga strona zaprosiła mnie wcześniej: jesteśmy znajomymi.
				delete s.out[target.id];
				s.friends[target.id] = target.name;
			}
		});
		if (result === "full") {
			this.note(ws, "Ta osoba ma za dużo zaproszeń");
		} else if (result === "friends") {
			await this.announce();
		}

		await this.push();
	}

	async accept(uuid, ws) {
		if (!UUID.test(uuid ?? "")) {
			return;
		}

		const ok = await this.mutate((s) => {
			if (!s.in[uuid]) {
				return "none";
			}

			if (Object.keys(s.friends).length >= MAX_FRIENDS) {
				return "full";
			}

			s.friends[uuid] = s.in[uuid];
			delete s.in[uuid];
			return "ok";
		});
		if (ok === "full") {
			return this.note(ws, "Lista znajomych jest pełna");
		}

		if (ok !== "ok") {
			return;
		}

		const s = await this.load();
		await this.peer(uuid).answered(s.me, s.name, true).catch(() => {});
		await this.announce();
	}

	/** Usuwa znajomego, odrzuca zaproszenie albo cofa własne: wszystko to samo polecenie. Odrzucone zaproszenie blokuje nadawcę. */
	async remove(uuid) {
		if (!UUID.test(uuid ?? "")) {
			return;
		}

		const known = await this.mutate((s) => {
			const found = s.friends[uuid] || s.in[uuid] || s.out[uuid];
			if (s.in[uuid] && !s.blocked.includes(uuid)) {
				s.blocked.push(uuid);
				s.blocked = s.blocked.slice(-MAX_BLOCKED);
			}

			delete s.friends[uuid];
			delete s.in[uuid];
			delete s.out[uuid];
			delete s.pres[uuid];
			return Boolean(found);
		});
		if (known) {
			const s = await this.load();
			await this.peer(uuid).answered(s.me, s.name, false).catch(() => {});
		}

		await this.push();
	}

	/** Wiadomość do znajomego: dostaje ją, tylko gdy jest online i ma mnie na liście. */
	async message(ws, uuid, text, kind = "msg", room = "") {
		if (!UUID.test(uuid ?? "") || typeof text !== "string" || !text.trim()) {
			return;
		}

		// Screen to tylko nazwa pliku z hostingu (catbox.moe), nie sam obrazek.
		if (kind === "shot" && !/^[a-z0-9]{6}\.png$/.test(text)) {
			return;
		}

		const s = await this.load();
		if (!s.friends[uuid]) {
			return;
		}

		const delivered = await this.peer(uuid).deliver(s.me, s.name, text.trim().slice(0, MAX_TEXT), kind, room).catch(() => false);
		if (!delivered) {
			this.note(ws, "Znajomy jest offline");
		}
	}

	async deliver(uuid, name, text, kind, room = "") {
		const s = await this.load();
		const sockets = this.ctx.getWebSockets();
		if (!s.friends[uuid] || sockets.length === 0) {
			return false;
		}

		const payload = JSON.stringify(kind === "shot" ? { t: "shot", u: uuid, n: name, f: text } : kind === "pinv" ? { t: "pinv", u: uuid, n: name, m: text, room } : { t: "msg", u: uuid, n: name, m: text });
		for (const w of sockets) {
			try {
				w.send(payload);
			} catch {
				// połączenie się zamyka
			}
		}

		return true;
	}

	note(ws, text) {
		try {
			ws.send(JSON.stringify({ t: "note", m: text }));
		} catch {
			// połączenie się zamyka
		}
	}

	async webSocketClose(ws) {
		try {
			ws.close();
		} catch {
			// już zamknięte
		}

		if (this.ctx.getWebSockets().filter((w) => w !== ws).length === 0) {
			await this.announce(false);
		}
	}

	async webSocketError(ws) {
		await this.webSocketClose(ws);
	}

	/** Wysyła pełny stan do jednego połączenia albo do wszystkich. */
	async push(only) {
		{
			const s = await this.load();
			const text = JSON.stringify({
				t: "state",
				friends: Object.entries(s.friends).map(([u, n]) => ({ u, n, on: s.pres[u]?.on === true, s: s.pres[u]?.s ?? "" })),
				in: Object.entries(s.in).map(([u, n]) => ({ u, n })),
				out: Object.entries(s.out).map(([u, n]) => ({ u, n })),
				show: s.show,
			});
			for (const ws of only ? [only] : this.ctx.getWebSockets()) {
				try {
					ws.send(text);
				} catch {
					// połączenie się zamyka
				}
			}
		}
	}
}

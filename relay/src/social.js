// Znajomi dla AIO PvP: jeden obiekt User na gracza (klucz = UUID z Mojanga). Trzyma listę znajomych i zaproszenia,
// a o zmianach statusu daje znać obiektom znajomych bezpośrednio (RPC), bez żadnej wspólnej bazy.
import { DurableObject } from "cloudflare:workers";

export const NAME = /^[A-Za-z0-9_]{1,16}$/;
export const UUID = /^[0-9a-f]{32}$/;
const MAX_FRIENDS = 100;
const MAX_PENDING = 50;
const MAX_MESSAGE = 256;
/** Najwyżej tyle wiadomości od jednego połączenia na sekundę; nadmiar ignorujemy. */
const MIN_GAP_MS = 150;

/** Nick -> UUID. W trybie testowym (bez Mojanga) UUID wynika z samego nicku. */
export async function lookup(env, name) {
	if (env.ALLOW_UNVERIFIED === "1") {
		return { id: fakeId(name), name };
	}

	try {
		const answer = await fetch(`https://api.mojang.com/users/profiles/minecraft/${encodeURIComponent(name)}`);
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

	async fetch(request) {
		const id = request.headers.get("X-Uuid");
		const name = request.headers.get("X-Player");
		if (!UUID.test(id ?? "") || !NAME.test(name ?? "")) {
			return new Response("bad request", { status: 400 });
		}

		const pair = new WebSocketPair();
		const [client, server] = Object.values(pair);
		this.ctx.acceptWebSocket(server);
		server.serializeAttachment({ last: 0 });
		await this.ctx.storage.put({ me: id, name });
		// Starsze połączenia tego samego gracza zostają (kilka instancji gry naraz), ale status liczymy po liczbie połączeń.
		await this.refresh();
		await this.announce();
		this.push();
		return new Response(null, { status: 101, webSocket: client });
	}

	async load() {
		const s = await this.ctx.storage.get(["friends", "in", "out", "pres", "server", "name", "me", "show"]);
		return {
			friends: s.get("friends") ?? {},
			in: s.get("in") ?? {},
			out: s.get("out") ?? {},
			pres: s.get("pres") ?? {},
			server: s.get("server") ?? "",
			name: s.get("name") ?? "",
			me: s.get("me") ?? "",
			show: s.get("show") ?? true,
		};
	}

	online() {
		return this.ctx.getWebSockets().length > 0;
	}

	/** Co widzi znajomy: czy jestem online i (jeśli pozwalam) na jakim serwerze. */
	async status() {
		const s = await this.load();
		return { name: s.name, on: this.online(), s: s.show && this.online() ? s.server : "" };
	}

	/** Przy połączeniu pytamy znajomych o ich aktualny status (nic nie wisi w pamięci obiektu). */
	async refresh() {
		const s = await this.load();
		await Promise.all(Object.keys(s.friends).map(async (u) => {
			try {
				s.pres[u] = await this.peer(u).status();
			} catch {
				// znajomy chwilowo niedostępny: zostaje stary status
			}
		}));
		await this.ctx.storage.put("pres", s.pres);
	}

	async announce() {
		const s = await this.load();
		const status = { name: s.name, on: this.online(), s: s.show && this.online() ? s.server : "" };
		await Promise.all(Object.keys(s.friends).map((u) => this.peer(u).presence(s.me, status).catch(() => {})));
	}

	peer(uuid) {
		return this.env.USER.get(this.env.USER.idFromName(uuid));
	}

	// --- Wywołania od obiektów innych graczy ---

	async presence(uuid, status) {
		const s = await this.load();
		if (!s.friends[uuid]) {
			return;
		}

		s.pres[uuid] = status;
		s.friends[uuid] = status.name || s.friends[uuid];
		await this.ctx.storage.put({ pres: s.pres, friends: s.friends });
		this.push();
	}

	/** Ktoś prosi mnie o znajomość; jeśli sam go zapraszałem, od razu zostajemy znajomymi. */
	async request(uuid, name) {
		const s = await this.load();
		if (s.friends[uuid]) {
			return "friends";
		}

		if (s.out[uuid]) {
			delete s.out[uuid];
			s.friends[uuid] = name;
			await this.ctx.storage.put({ out: s.out, friends: s.friends });
			this.push();
			return "friends";
		}

		if (Object.keys(s.in).length >= MAX_PENDING && !s.in[uuid]) {
			return "full";
		}

		s.in[uuid] = name;
		await this.ctx.storage.put("in", s.in);
		this.push();
		return "sent";
	}

	/** Druga strona przyjęła moje zaproszenie albo usunęła mnie z listy. */
	async answered(uuid, name, ok) {
		const s = await this.load();
		const had = s.out[uuid] !== undefined;
		delete s.out[uuid];
		delete s.in[uuid];
		if (ok && had) {
			s.friends[uuid] = name;
		} else if (!ok) {
			delete s.friends[uuid];
			delete s.pres[uuid];
		}

		await this.ctx.storage.put({ out: s.out, in: s.in, friends: s.friends, pres: s.pres });
		this.push();
		if (ok && had) {
			const st = await this.status();
			await this.peer(uuid).presence(s.me, st).catch(() => {});
		}
	}

	// --- Wiadomości od klienta ---

	async webSocketMessage(ws, message) {
		if (typeof message !== "string" || message.length > MAX_MESSAGE) {
			return;
		}

		const a = ws.deserializeAttachment();
		const now = Date.now();
		if (!a || now - a.last < MIN_GAP_MS) {
			return;
		}

		a.last = now;
		ws.serializeAttachment(a);
		let data;
		try {
			data = JSON.parse(message);
		} catch {
			return;
		}

		const s = await this.load();
		switch (data.t) {
			case "list":
				this.push(ws);
				break;
			case "server": {
				const value = typeof data.s === "string" ? data.s.slice(0, 64) : "";
				if (value !== s.server) {
					await this.ctx.storage.put("server", value);
					await this.announce();
				}

				break;
			}
			case "show": {
				await this.ctx.storage.put("show", data.v === true);
				await this.announce();
				break;
			}
			case "add":
				await this.add(ws, s, data.name);
				break;
			case "accept":
				await this.accept(s, data.u);
				break;
			case "remove":
				await this.remove(s, data.u);
				break;
		}
	}

	async add(ws, s, name) {
		if (typeof name !== "string" || !NAME.test(name)) {
			return this.note(ws, "Zły nick");
		}

		const target = await lookup(this.env, name);
		if (!target) {
			return this.note(ws, "Nie ma takiego gracza");
		}

		if (target.id === s.me) {
			return this.note(ws, "To ty");
		}

		if (s.friends[target.id]) {
			return this.note(ws, "Już jesteście znajomymi");
		}

		if (Object.keys(s.friends).length >= MAX_FRIENDS) {
			return this.note(ws, "Lista znajomych jest pełna");
		}

		// Jeśli ta osoba już mnie zaprosiła, dodanie jej jest przyjęciem zaproszenia.
		if (s.in[target.id]) {
			return this.accept(s, target.id);
		}

		if (Object.keys(s.out).length >= MAX_PENDING) {
			return this.note(ws, "Za dużo wysłanych zaproszeń");
		}

		s.out[target.id] = target.name;
		await this.ctx.storage.put("out", s.out);
		const result = await this.peer(target.id).request(s.me, s.name);
		if (result === "full") {
			delete s.out[target.id];
			await this.ctx.storage.put("out", s.out);
			this.note(ws, "Ta osoba ma za dużo zaproszeń");
		} else if (result === "friends") {
			// Druga strona zaprosiła mnie wcześniej (jej wpis "out" się skonsumował): jesteśmy znajomymi.
			delete s.out[target.id];
			s.friends[target.id] = target.name;
			await this.ctx.storage.put({ out: s.out, friends: s.friends });
			const st = await this.status();
			await this.peer(target.id).presence(s.me, st).catch(() => {});
		}

		this.push();
	}

	async accept(s, uuid) {
		if (!UUID.test(uuid ?? "") || !s.in[uuid]) {
			return;
		}

		const name = s.in[uuid];
		delete s.in[uuid];
		s.friends[uuid] = name;
		await this.ctx.storage.put({ in: s.in, friends: s.friends });
		await this.peer(uuid).answered(s.me, s.name, true).catch(() => {});
		const st = await this.status();
		await this.peer(uuid).presence(s.me, st).catch(() => {});
		this.push();
	}

	/** Usuwa znajomego, odrzuca zaproszenie albo cofa własne: wszystko to samo polecenie. */
	async remove(s, uuid) {
		if (!UUID.test(uuid ?? "")) {
			return;
		}

		const known = s.friends[uuid] || s.in[uuid] || s.out[uuid];
		if (!known) {
			return;
		}

		delete s.friends[uuid];
		delete s.in[uuid];
		delete s.out[uuid];
		delete s.pres[uuid];
		await this.ctx.storage.put({ friends: s.friends, in: s.in, out: s.out, pres: s.pres });
		await this.peer(uuid).answered(s.me, s.name, false).catch(() => {});
		this.push();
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

		// getWebSockets() może jeszcze liczyć to połączenie: status liczymy bez niego.
		const left = this.ctx.getWebSockets().filter((w) => w !== ws).length;
		if (left === 0) {
			const s = await this.load();
			await Promise.all(Object.keys(s.friends).map((u) => this.peer(u).presence(s.me, { name: s.name, on: false, s: "" }).catch(() => {})));
		}
	}

	async webSocketError(ws) {
		await this.webSocketClose(ws);
	}

	/** Wysyła pełny stan do jednego połączenia albo do wszystkich. */
	push(only) {
		this.load().then((s) => {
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
		});
	}
}

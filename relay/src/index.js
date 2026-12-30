// Relay pozycji party dla Kerf Client: Worker przyjmuje połączenie WebSocket, sprawdza nick w serwerze sesji Mojanga
// i oddaje je obiektowi pokoju (jeden pokój = jedno party). Pokój zbiera pozycje i rozsyła je w zbiorczych paczkach.
import { DurableObject } from "cloudflare:workers";
import { User, fakeId } from "./social.js";

export { User };

const NAME = /^[A-Za-z0-9_]{1,16}$/;
const ROOM = /^[0-9a-f]{32}$/;
const SID = /^[0-9a-f]{16,64}$/;
const MAX_MEMBERS = 64;
const MAX_MESSAGE = 700;
/**
 * Wiadomości party (zaproszenia, skład, notatki): wiadro żetonów zamiast sztywnego odstępu. Klient wysyła jedną na tick (50 ms),
 * ale sieć potrafi skleić kilka ramek w jedną paczkę i wtedy przychodzą w tej samej milisekundzie; sztywny odstęp je gubił.
 * Do PM_BURST naraz, potem jedna na PM_GAP_MS.
 */
const PM_GAP_MS = 30;
const PM_BURST = 20;
/** Najwyżej 5 wiadomości na sekundę od jednego gracza; nadmiar jest ignorowany. */
const MIN_GAP_MS = 200;
/** Paczka z pozycjami wychodzi najwyżej co tyle ms, niezależnie od liczby wiadomości. */
const FLUSH_MS = 500;
/**
 * A party this small gets every position at once. Waiting for a batch keeps the object awake, and the free plan counts
 * that time; sent messages are not counted. Bigger parties still get batches, there the messages would grow too fast.
 */
const DIRECT_MEMBERS = 8;
/** Pozycji starszej niż tyle ms nie wysyłamy: gracz przestał pisać (wyszedł, wiszą stare dane). */
const STALE_MS = 120_000;
// Po zerwaniu połączenia bez "away"/"leave" (wyłączona gra, crash) gracz ma tyle czasu na powrót, zanim reszta dostanie "left".
const GONE_GRACE_MS = 45_000;

export default {
	async fetch(request, env) {
		const url = new URL(request.url);
		if (url.pathname === "/health") {
			return new Response("ok");
		}

		if (url.pathname === "/social") {
			return social(request, url, env);
		}

		if (url.pathname !== "/ws") {
			return new Response("not found", { status: 404 });
		}

		if (request.headers.get("Upgrade") !== "websocket") {
			return new Response("expected websocket", { status: 426 });
		}

		const name = url.searchParams.get("name") ?? "";
		const room = url.searchParams.get("room") ?? "";
		const sid = url.searchParams.get("sid") ?? "";
		if (!NAME.test(name) || !ROOM.test(room) || !SID.test(sid)) {
			return new Response("bad request", { status: 400 });
		}

		const who = env.ALLOW_UNVERIFIED === "1" ? { id: fakeId(name), name } : await profile(env, name, sid);
		if (!who) {
			return new Response("not verified", { status: 403 });
		}

		// Jeden gracz = jedno party naraz: jeśli jest już żywo w innym pokoju, nie wpuszczamy go do drugiego.
		const other = await claimRoom(env, who, room);
		if (other) {
			return new Response("already in another party", { status: 409, headers: { "X-Party-Room": other } });
		}

		const stub = env.ROOM.get(env.ROOM.idFromName(room));
		const forwarded = new Request(request);
		forwarded.headers.set("X-Player", name);
		return stub.fetch(forwarded);
	},
};

/**
 * Rejestr "w którym pokoju jest gracz" trzyma obiekt User (po UUID z Mojanga). Zwraca pokój, w którym gracz jest jeszcze
 * żywo połączony (wtedy wejście do nowego jest odrzucone), albo null i zapisuje nowy pokój. Zapis tylko przy zmianie pokoju.
 */
async function claimRoom(env, who, room) {
	const user = env.USER.get(env.USER.idFromName(who.id));
	const ask = async (force) => (await user.fetch("https://user/party", { method: "POST", headers: { "X-Room": room, "X-Force": force ? "1" : "0" } })).json();
	const current = (await ask(false)).room;
	if (!current) {
		return null;
	}

	// Wpis może być stary (pokój już pusty albo gracz odszedł): liczy się tylko żywe połączenie.
	const answer = await env.ROOM.get(env.ROOM.idFromName(current)).fetch(`https://room/has?name=${encodeURIComponent(who.name)}`);
	if ((await answer.json()).has) {
		return current;
	}

	await ask(true);
	return null;
}

/** Połączenie znajomych: tożsamość (UUID) bierzemy z odpowiedzi Mojanga, nie od klienta. */
async function social(request, url, env) {
	if (request.headers.get("Upgrade") !== "websocket") {
		return new Response("expected websocket", { status: 426 });
	}

	const name = url.searchParams.get("name") ?? "";
	const sid = url.searchParams.get("sid") ?? "";
	if (!NAME.test(name) || !SID.test(sid)) {
		return new Response("bad request", { status: 400 });
	}

	// Nick i UUID bierzemy z odpowiedzi Mojanga (poprawna wielkość liter), nie od klienta.
	const who = env.ALLOW_UNVERIFIED === "1" ? { id: fakeId(name), name } : await profile(env, name, sid);
	if (!who) {
		return new Response("not verified", { status: 403 });
	}

	const forwarded = new Request(request);
	forwarded.headers.set("X-Player", who.name);
	forwarded.headers.set("X-Uuid", who.id);
	return env.USER.get(env.USER.idFromName(who.id)).fetch(forwarded);
}

/** Profil z hasJoined: Mojang potwierdza, że gracz chwilę temu "wszedł na serwer" o tym id (dowód, że zna swoje konto). Null = nie zweryfikowany. */
async function profile(env, name, sid) {
	try {
		// Mojang blokuje zapytania z Cloudflare: gdy jest pośrednik (PROXY_URL), pytamy przez niego.
		const answer = env.PROXY_URL
			? await fetch(`${env.PROXY_URL}?name=${encodeURIComponent(name)}&sid=${sid}`, { headers: { "X-Key": env.PROXY_KEY ?? "" } })
			: await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${encodeURIComponent(name)}&serverId=${sid}`);
		if (answer.status !== 200) {
			console.log("hasJoined", name, answer.status);
			return null;
		}

		const p = await answer.json();
		console.log("hasJoined ok", name, p.name, typeof p.id);
		return typeof p.name === "string" && p.name.toLowerCase() === name.toLowerCase() && /^[0-9a-f]{32}$/.test(p.id ?? "") ? { id: p.id, name: p.name } : null;
	} catch {
		return null;
	}
}

/** Wiadro żetonów wiadomości party w załączniku połączenia: false = limit przekroczony. */
function takeToken(attachment, now) {
	const tokens = Math.min(PM_BURST, (attachment.tokens ?? PM_BURST) + (now - (attachment.pm ?? 0)) / PM_GAP_MS);
	attachment.pm = now;
	if (tokens < 1) {
		attachment.tokens = tokens;
		return false;
	}

	attachment.tokens = tokens - 1;
	return true;
}

export class Room extends DurableObject {
	constructor(ctx, env) {
		super(ctx, env);
		this.lastFlush = 0;
		this.alarmPending = false;
	}

	async fetch(request) {
		const url = new URL(request.url);
		if (url.pathname === "/has") {
			return Response.json({ has: this.has(url.searchParams.get("name") ?? "") });
		}

		const name = request.headers.get("X-Player");
		if (!name || !NAME.test(name)) {
			return new Response("bad request", { status: 400 });
		}

		const sockets = this.open();
		const same = sockets.filter((ws) => ws.deserializeAttachment()?.name === name);
		if (sockets.length - same.length >= MAX_MEMBERS) {
			return new Response("room full", { status: 429 });
		}

		// Ten sam gracz łączy się ponownie (np. po zerwaniu): stare połączenie zamykamy.
		for (const ws of same) {
			ws.serializeAttachment({ ...ws.deserializeAttachment(), closed: true });
			ws.close(1000, "replaced");
		}

		const pair = new WebSocketPair();
		const [client, server] = Object.values(pair);
		this.ctx.acceptWebSocket(server);
		server.serializeAttachment({ name, last: 0, hello: 0, pos: null, pm: 0, tokens: PM_BURST, seen: Date.now() });
		// Lista członków w paczce się zmieniła: rozsyłamy ją od razu.
		this.schedule();
		return new Response(null, { status: 101, webSocket: client });
	}

	async webSocketMessage(ws, message) {
		if (typeof message !== "string" || message.length > MAX_MESSAGE) {
			return;
		}

		const attachment = ws.deserializeAttachment();
		const now = Date.now();
		if (!attachment) {
			return;
		}

		let data;
		try {
			data = JSON.parse(message);
		} catch {
			return;
		}

		attachment.seen = now;
		// Osobne limity: hello (od razu po połączeniu) nie może zjadać pierwszej pozycji.
		if (data.t === "pos" && now - attachment.last >= MIN_GAP_MS && [data.x, data.y, data.z].every((v) => Number.isFinite(v) && Math.abs(v) < 3.0e7)) {
			// Pozycja siedzi w załączniku połączenia: przeżywa uśpienie obiektu (pamięć by zniknęła).
			attachment.last = now;
			attachment.pos = { x: data.x, y: data.y, z: data.z, d: String(data.d ?? "").slice(0, 32), t: now };
			ws.serializeAttachment(attachment);
			this.schedule();
		} else if (data.t === "pm" && typeof data.m === "string" && data.m.length <= 600 && takeToken(attachment, now)) {
			// Wiadomość party do jednego członka (to) albo do wszystkich pozostałych; nadawca zawsze z weryfikacji, nie od klienta.
			ws.serializeAttachment(attachment);
			const to = typeof data.to === "string" ? data.to.toLowerCase() : null;
			const payload = JSON.stringify({ t: "pm", from: attachment.name, m: data.m });
			for (const other of this.open()) {
				const name = other.deserializeAttachment()?.name;
				if (other !== ws && name !== attachment.name && (to === null || name?.toLowerCase() === to)) {
					try {
						other.send(payload);
					} catch {
						// zamykane połączenie
					}
				}
			}
		} else if (data.t === "away") {
			// Gracz zmienia serwer, ale gra działa: party zostaje na czas powrotu, więc zamknięcie połączenia nie jest ogłaszane.
			attachment.quiet = true;
			ws.serializeAttachment(attachment);
		} else if (data.t === "bye") {
			// Klient przenosi się do innego pokoju: ten socket przestaje się liczyć jako obecność (bez ogłaszania `left`).
			attachment.closed = true;
			attachment.quiet = true;
			ws.serializeAttachment(attachment);
		} else if (data.t === "leave") {
			// Gracz opuścił party celowo: reszta pokoju od razu o tym wie.
			attachment.closed = true;
			attachment.quiet = true;
			ws.serializeAttachment(attachment);
			const payload = JSON.stringify({ t: "left", name: attachment.name });
			for (const other of this.open()) {
				if (other.deserializeAttachment()?.name !== attachment.name) {
					try {
						other.send(payload);
					} catch {
						// zamykane połączenie
					}
				}
			}

			try {
				ws.close(1000, "left");
			} catch {
				// już zamknięte
			}

			this.schedule();
		} else if (data.t === "hello" && now - attachment.hello >= MIN_GAP_MS) {
			// Nowy członek od razu dostaje to, co pokój już wie (bez czekania na ruch innych).
			attachment.hello = now;
			ws.serializeAttachment(attachment);
			ws.send(this.snapshot(now));
		}
	}

	schedule() {
		const now = Date.now();
		if (now - this.lastFlush >= FLUSH_MS || this.open().length <= DIRECT_MEMBERS) {
			this.flush();
		} else if (!this.alarmPending) {
			// Licznik w pamięci zamiast alarmu: alarm to zapis do magazynu, a darmowy plan liczy wiersze zapisu.
			this.alarmPending = true;
			setTimeout(() => {
				this.alarmPending = false;
				this.flush();
			}, this.lastFlush + FLUSH_MS - now);
		}
	}

	async alarm() {
		this.alarmPending = false;
		this.flush();
	}

	async webSocketClose(ws) {
		this.gone(ws);
	}

	async webSocketError(ws) {
		this.gone(ws);
	}

	/**
	 * Gracz się rozłączył: lista członków musi go zgubić od razu. W tym handlerze getWebSockets() wciąż zwraca zamykane połączenie,
	 * więc oznaczamy je w załączniku i pomijamy w paczce; inaczej inni dalej wysyłali mu wiadomości party przez serwer (w próżnię).
	 */
	gone(ws) {
		try {
			const a = ws.deserializeAttachment();
			if (a) {
				a.closed = true;
				ws.serializeAttachment(a);
				if (!a.quiet && a.name) {
					// Połączenie zniknęło bez zapowiedzi (gra wyłączona): jeśli nie wróci, reszta usuwa go z party.
					setTimeout(() => this.announceGone(a.name), GONE_GRACE_MS);
				}
			}
		} catch {
			// już zamknięte
		}

		try {
			ws.close();
		} catch {
			// już zamknięte
		}

		this.schedule();
	}

	announceGone(name) {
		if (this.has(name)) {
			return;
		}

		const payload = JSON.stringify({ t: "left", name });
		for (const other of this.open()) {
			try {
				other.send(payload);
			} catch {
				// zamykane połączenie
			}
		}
	}

	/** Czy gracz ma tu żywe połączenie: otwarte i odzywało się w ciągu STALE_MS (klient wysyła sygnał życia co 15 s). */
	has(name) {
		const now = Date.now();
		return this.open().some((ws) => {
			const a = ws.deserializeAttachment();
			return a?.name?.toLowerCase() === name.toLowerCase() && now - (a.seen ?? 0) <= STALE_MS;
		});
	}

	/** Otwarte połączenia pokoju (bez tych, które właśnie się zamykają). */
	open() {
		return this.ctx.getWebSockets().filter((ws) => {
			try {
				return !ws.deserializeAttachment()?.closed;
			} catch {
				return false;
			}
		});
	}

	snapshot(now) {
		const players = {};
		const members = [];
		for (const ws of this.open()) {
			const a = ws.deserializeAttachment();
			if (a?.name && !members.includes(a.name)) {
				members.push(a.name);
			}

			const p = a?.pos;
			// Po zamianie połączenia stare jeszcze chwilę żyje: bierzemy nowszą pozycję.
			if (p && now - p.t <= STALE_MS && !(players[a.name] && players[a.name][4] <= now - p.t)) {
				players[a.name] = [p.x, p.y, p.z, p.d, now - p.t];
			}
		}

		return JSON.stringify({ t: "snap", p: players, m: members });
	}

	flush() {
		const now = Date.now();
		this.lastFlush = now;
		const text = this.snapshot(now);
		for (const ws of this.open()) {
			try {
				ws.send(text);
			} catch {
				// Zamykane połączenie: sprzątnie je webSocketClose.
			}
		}
	}
}

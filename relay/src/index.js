// Relay pozycji party dla AIO PvP: Worker przyjmuje połączenie WebSocket, sprawdza nick w serwerze sesji Mojanga
// i oddaje je obiektowi pokoju (jeden pokój = jedno party). Pokój zbiera pozycje i rozsyła je w zbiorczych paczkach.
import { DurableObject } from "cloudflare:workers";
import { User, fakeId } from "./social.js";

export { User };

const NAME = /^[A-Za-z0-9_]{1,16}$/;
const ROOM = /^[0-9a-f]{32}$/;
const SID = /^[0-9a-f]{16,64}$/;
const MAX_MEMBERS = 64;
const MAX_MESSAGE = 512;
/** Najwyżej 5 wiadomości na sekundę od jednego gracza; nadmiar jest ignorowany. */
const MIN_GAP_MS = 200;
/** Paczka z pozycjami wychodzi najwyżej co tyle ms, niezależnie od liczby wiadomości. */
const FLUSH_MS = 500;
/** Pozycji starszej niż tyle ms nie wysyłamy: gracz przestał pisać (wyszedł, wiszą stare dane). */
const STALE_MS = 120_000;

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

		if (env.ALLOW_UNVERIFIED !== "1" && !(await verified(name, sid))) {
			return new Response("not verified", { status: 403 });
		}

		const stub = env.ROOM.get(env.ROOM.idFromName(room));
		const forwarded = new Request(request);
		forwarded.headers.set("X-Player", name);
		return stub.fetch(forwarded);
	},
};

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

	const id = env.ALLOW_UNVERIFIED === "1" ? fakeId(name) : await profileId(name, sid);
	if (!id) {
		return new Response("not verified", { status: 403 });
	}

	const forwarded = new Request(request);
	forwarded.headers.set("X-Player", name);
	forwarded.headers.set("X-Uuid", id);
	return env.USER.get(env.USER.idFromName(id)).fetch(forwarded);
}

/** UUID gracza z hasJoined (null = nie zweryfikowany). */
async function profileId(name, sid) {
	try {
		const answer = await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${encodeURIComponent(name)}&serverId=${sid}`);
		if (answer.status !== 200) {
			return null;
		}

		const profile = await answer.json();
		return typeof profile.id === "string" && /^[0-9a-f]{32}$/.test(profile.id) && profile.name.toLowerCase() === name.toLowerCase() ? profile.id : null;
	} catch {
		return null;
	}
}

/** Gracz musiał chwilę temu "wejść na serwer" o tym id w Mojangu: to dowód, że zna swoje konto. */
async function verified(name, sid) {
	try {
		const answer = await fetch(`https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${encodeURIComponent(name)}&serverId=${sid}`);
		if (answer.status !== 200) {
			return false;
		}

		const profile = await answer.json();
		return typeof profile.name === "string" && profile.name.toLowerCase() === name.toLowerCase();
	} catch {
		return false;
	}
}

export class Room extends DurableObject {
	constructor(ctx, env) {
		super(ctx, env);
		this.lastFlush = 0;
		this.alarmPending = false;
	}

	async fetch(request) {
		const name = request.headers.get("X-Player");
		if (!name || !NAME.test(name)) {
			return new Response("bad request", { status: 400 });
		}

		const sockets = this.ctx.getWebSockets();
		const same = sockets.filter((ws) => ws.deserializeAttachment()?.name === name);
		if (sockets.length - same.length >= MAX_MEMBERS) {
			return new Response("room full", { status: 429 });
		}

		// Ten sam gracz łączy się ponownie (np. po zerwaniu): stare połączenie zamykamy.
		for (const ws of same) {
			ws.close(1000, "replaced");
		}

		const pair = new WebSocketPair();
		const [client, server] = Object.values(pair);
		this.ctx.acceptWebSocket(server);
		server.serializeAttachment({ name, last: 0, hello: 0, pos: null });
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

		// Osobne limity: hello (od razu po połączeniu) nie może zjadać pierwszej pozycji.
		if (data.t === "pos" && now - attachment.last >= MIN_GAP_MS && [data.x, data.y, data.z].every((v) => Number.isFinite(v) && Math.abs(v) < 3.0e7)) {
			// Pozycja siedzi w załączniku połączenia: przeżywa uśpienie obiektu (pamięć by zniknęła).
			attachment.last = now;
			attachment.pos = { x: data.x, y: data.y, z: data.z, d: String(data.d ?? "").slice(0, 32), t: now };
			ws.serializeAttachment(attachment);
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
		if (now - this.lastFlush >= FLUSH_MS) {
			this.flush();
		} else if (!this.alarmPending) {
			this.alarmPending = true;
			this.ctx.storage.setAlarm(this.lastFlush + FLUSH_MS);
		}
	}

	async alarm() {
		this.alarmPending = false;
		this.flush();
	}

	snapshot(now) {
		const players = {};
		for (const ws of this.ctx.getWebSockets()) {
			const a = ws.deserializeAttachment();
			const p = a?.pos;
			// Po zamianie połączenia stare jeszcze chwilę żyje: bierzemy nowszą pozycję.
			if (p && now - p.t <= STALE_MS && !(players[a.name] && players[a.name][4] <= now - p.t)) {
				players[a.name] = [p.x, p.y, p.z, p.d, now - p.t];
			}
		}

		return JSON.stringify({ t: "snap", p: players });
	}

	flush() {
		const now = Date.now();
		this.lastFlush = now;
		const text = this.snapshot(now);
		for (const ws of this.ctx.getWebSockets()) {
			try {
				ws.send(text);
			} catch {
				// Zamykane połączenie: sprzątnie je webSocketClose.
			}
		}
	}
}

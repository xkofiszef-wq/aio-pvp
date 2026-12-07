// Test znajomych: `npx wrangler dev --var ALLOW_UNVERIFIED:1 --port 8799`, potem `node test/social.test.mjs`.
import WebSocket from "ws";
import assert from "node:assert";

const BASE = process.env.RELAY ?? "ws://127.0.0.1:8799";
const sid = "a".repeat(32);
const wait = (ms) => new Promise((r) => setTimeout(r, ms));
const nick = "T" + Math.random().toString(36).slice(2, 8);

function open(name) {
	return new Promise((resolve, reject) => {
		const ws = new WebSocket(`${BASE}/social?name=${name}&sid=${sid}`);
		ws.messages = [];
		ws.on("message", (m) => { const t = m.toString(); if (t !== "pong") ws.messages.push(JSON.parse(t)); });
		ws.on("open", () => resolve(ws));
		ws.on("error", reject);
		ws.on("unexpected-response", (_r, res) => reject(new Error("HTTP " + res.statusCode)));
	});
}
const state = (ws) => [...ws.messages].reverse().find((m) => m.t === "state");
const say = async (ws, o) => { ws.send(JSON.stringify(o)); await wait(500); };

const a = await open(nick + "A");
const b = await open(nick + "B");
await say(a, { t: "add", name: nick + "B" });
assert.strictEqual(state(a).out.length, 1, "A ma wysłane zaproszenie");
assert.strictEqual(state(b).in.length, 1, "B ma zaproszenie");

const aid = state(b).in[0].u;
await say(b, { t: "accept", u: aid });
assert.strictEqual(state(a).friends.length, 1, "A ma znajomego");
assert.strictEqual(state(b).friends.length, 1, "B ma znajomego");
assert.strictEqual(state(a).friends[0].on, true, "B widać online");

await say(b, { t: "server", s: "mc.example.net" });
assert.strictEqual(state(a).friends[0].s, "mc.example.net", "A widzi serwer B");
await say(b, { t: "show", v: false });
assert.strictEqual(state(a).friends[0].s, "", "po wyłączeniu udostępniania serwer znika");

b.close();
await wait(800);
assert.strictEqual(state(a).friends[0].on, false, "po wyjściu B jest offline");

// Wzajemne zaproszenia = od razu znajomi; nick nieistniejący/zły daje komunikat.
const c = await open(nick + "C");
const d = await open(nick + "D");
await say(c, { t: "add", name: nick + "D" });
await say(d, { t: "add", name: nick + "C" });
assert.strictEqual(state(c).friends.length, 1);
assert.strictEqual(state(d).friends.length, 1);
await say(c, { t: "add", name: "zły nick" });
assert.ok(c.messages.some((m) => m.t === "note"), "zły nick daje komunikat");

// Usunięcie działa po obu stronach.
await say(c, { t: "remove", u: state(c).friends[0].u });
assert.strictEqual(state(c).friends.length, 0);
assert.strictEqual(state(d).friends.length, 0);

// Ping dostaje pong bez budzenia obiektu.
const pong = new Promise((r) => a.once("message", (m) => m.toString() === "pong" && r(true)));
a.send("ping");
assert.ok(await pong);

await assert.rejects(open("zły nick!"), /HTTP 400/);
for (const ws of [a, c, d]) ws.close();
console.log("SOCIAL TESTS OK");
process.exit(0);

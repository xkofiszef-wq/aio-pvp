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

await say(b, { t: "show", v: true });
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

// Jednoczesne wzajemne zaproszenia: nic się nie gubi, oboje kończą jako znajomi.
const e = await open(nick + "E");
const g = await open(nick + "G");
e.send(JSON.stringify({ t: "add", name: nick + "G" }));
g.send(JSON.stringify({ t: "add", name: nick + "E" }));
await wait(1200);
assert.strictEqual(state(e).friends.length, 1, "E ma znajomego po wyścigu");
assert.strictEqual(state(g).friends.length, 1, "G ma znajomego po wyścigu");
assert.strictEqual(state(e).out.length + state(g).out.length + state(e).in.length + state(g).in.length, 0, "żadnych wiszących zaproszeń");

// Odrzucone zaproszenie blokuje nadawcę: kolejne nie lądują u odbiorcy.
const h = await open(nick + "H");
const k = await open(nick + "K");
await say(h, { t: "add", name: nick + "K" });
await say(k, { t: "remove", u: state(k).in[0].u });
await say(h, { t: "remove", u: state(h).out[0]?.u ?? "0".repeat(32) });
await say(h, { t: "add", name: nick + "K" });
assert.strictEqual(state(k).in.length, 0, "zablokowany nadawca nie zaśmieca zaproszeń");

// Limit połączeń na gracza.
const extra = [];
for (let i = 0; i < 6; i++) extra.push(await open(nick + "M").catch((err) => err));
assert.ok(extra.some((x) => x instanceof Error && /429/.test(x.message)), "szósta kopia jest odrzucona");
extra.filter((x) => !(x instanceof Error)).forEach((x) => x.close());

// Seria wiadomości bez przerwy (show + server): obie dochodzą.
const p = await open(nick + "P");
const q = await open(nick + "Q");
await say(p, { t: "add", name: nick + "Q" });
await say(q, { t: "accept", u: state(q).in[0].u });
p.send(JSON.stringify({ t: "show", v: true }));
p.send(JSON.stringify({ t: "server", s: "burst.example" }));
await wait(1000);
assert.strictEqual(state(q).friends[0].s, "burst.example", "show i server wysłane razem dochodzą");
// Drugie połączenie tego samego gracza nie kasuje adresu serwera.
const p2 = await open(nick + "P");
await wait(800);
assert.strictEqual(state(q).friends[0].s, "burst.example", "drugie okno nie czyści adresu");
p2.close();

// Wiadomość do znajomego: online dostaje, offline daje komunikat.
const qid = state(p).friends[0].u;
p.send(JSON.stringify({ t: "msg", u: qid, m: "czesc" }));
await wait(600);
assert.ok(q.messages.some((m) => m.t === "msg" && m.m === "czesc" && m.n === nick + "P"), "znajomy dostał wiadomość");
p.send(JSON.stringify({ t: "shot", u: qid, f: "abc123.png" }));
await wait(900);
assert.ok(q.messages.some((m) => m.t === "shot" && m.f === "abc123.png"), "znajomy dostał screena");
p.send(JSON.stringify({ t: "shot", u: qid, f: "../etc/passwd" }));
await wait(900);
assert.ok(!q.messages.some((m) => m.t === "shot" && m.f.includes("..")), "zły plik odrzucony");
p.send(JSON.stringify({ t: "pinv", u: qid, room: "c".repeat(32), m: "inv 1 1.0.75 ~" + nick + "P" }));
await wait(900);
assert.ok(q.messages.some((m) => m.t === "pinv" && m.room === "c".repeat(32)), "zaproszenie do party przez serwer dochodzi");
p.send(JSON.stringify({ t: "pinv", u: qid, room: "zły", m: "inv" }));
await wait(900);
assert.strictEqual(q.messages.filter((m) => m.t === "pinv").length, 1, "zły token pokoju odrzucony");
q.close();
await wait(800);
p.send(JSON.stringify({ t: "msg", u: qid, m: "halo" }));
await wait(600);
assert.ok(p.messages.some((m) => m.t === "note" && /offline/.test(m.m)), "offline daje komunikat");

// Ping dostaje pong bez budzenia obiektu.
const pong = new Promise((r) => a.once("message", (m) => m.toString() === "pong" && r(true)));
a.send("ping");
assert.ok(await pong);

await assert.rejects(open("zły nick!"), /HTTP 400/);
for (const ws of [a, c, d, e, g, h, k, p]) ws.close();
console.log("SOCIAL TESTS OK");
process.exit(0);

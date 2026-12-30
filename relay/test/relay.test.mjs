// Test: uruchom `npx wrangler dev --var ALLOW_UNVERIFIED:1 --port 8799` i potem `node test/relay.test.mjs`.
import WebSocket from "ws";
import assert from "node:assert";

const BASE = process.env.RELAY ?? "ws://127.0.0.1:8799";
const room = [...crypto.getRandomValues(new Uint8Array(16))].map((b) => b.toString(16).padStart(2, "0")).join("");
const sid = "a".repeat(32);

function open(name, r = room) {
	return new Promise((resolve, reject) => {
		const ws = new WebSocket(`${BASE}/ws?room=${r}&name=${name}&sid=${sid}`);
		ws.messages = [];
		ws.on("message", (m) => ws.messages.push(JSON.parse(m.toString())));
		ws.on("open", () => resolve(ws));
		ws.on("error", reject);
		ws.on("unexpected-response", (_req, res) => reject(new Error("HTTP " + res.statusCode)));
	});
}

const wait = (ms) => new Promise((r) => setTimeout(r, ms));
const lastSnap = (ws) => [...ws.messages].reverse().find((m) => m.t === "snap");

const alice = await open("Alice");
const bob = await open("Bob");
alice.send(JSON.stringify({ t: "pos", x: 100.5, y: 64, z: -2000, d: "overworld" }));
await wait(1200);
assert.deepStrictEqual(lastSnap(bob).p.Alice.slice(0, 4), [100.5, 64, -2000, "overworld"], "Bob dostaje pozycję Alice");

// Nowy członek dostaje pozycję stojącej Alice od razu po "hello".
const carol = await open("Carol");
carol.send(JSON.stringify({ t: "hello" }));
await wait(500);
assert.ok(lastSnap(carol).p.Alice, "Carol po hello widzi stojącą Alice");

// hello tuż przed pierwszą pozycją nie może jej zjadać (limit szybkości liczy je osobno).
const dave = await open("Dave");
dave.send(JSON.stringify({ t: "hello" }));
await wait(50);
dave.send(JSON.stringify({ t: "pos", x: 7, y: 8, z: 9, d: "overworld" }));
await wait(1200);
assert.deepStrictEqual(lastSnap(bob).p.Dave.slice(0, 3), [7, 8, 9], "pierwsza pozycja po hello dociera");

// Limit szybkości: druga wiadomość w ciągu 200 ms jest ignorowana.
alice.send(JSON.stringify({ t: "pos", x: 1, y: 1, z: 1, d: "overworld" }));
alice.send(JSON.stringify({ t: "pos", x: 2, y: 2, z: 2, d: "overworld" }));
await wait(1200);
assert.strictEqual(lastSnap(bob).p.Alice[0], 1, "druga wiadomość zignorowana przez limit");

// Wiadomość party: do jednego członka i do wszystkich, nadawca z weryfikacji, nie do siebie.
bob.send(JSON.stringify({ t: "pm", to: "alice", m: "[aio]hi ~Bob" }));
await wait(300);
assert.ok(alice.messages.some((m) => m.t === "pm" && m.from === "Bob" && m.m === "[aio]hi ~Bob"), "Alice dostała pm od Boba");
assert.ok(!carol.messages.some((m) => m.t === "pm"), "Carol nie dostała cudzego pm");
bob.send(JSON.stringify({ t: "pm", m: "[aio]all ~Bob" }));
await wait(300);
assert.ok(carol.messages.some((m) => m.t === "pm" && m.m === "[aio]all ~Bob"), "do wszystkich dociera");
assert.ok(!bob.messages.some((m) => m.t === "pm"), "nadawca nie dostaje własnego pm");
assert.ok(lastSnap(bob).m.includes("Alice"), "paczka ma listę członków");

// Kilka wiadomości party sklejonych przez sieć (ta sama chwila na serwerze) nie ginie.
for (let i = 0; i < 10; i++) {
	bob.send(JSON.stringify({ t: "pm", to: "alice", m: `[aio]burst${i} ~Bob` }));
}
await wait(400);
assert.strictEqual(alice.messages.filter((m) => m.t === "pm" && m.m.startsWith("[aio]burst")).length, 10, "seria wiadomości party dochodzi w całości");

// Śmieci nie psują pokoju.
alice.send("nie json");
alice.send(JSON.stringify({ t: "pos", x: "abc", y: 1, z: 1 }));
await wait(300);

// Inny pokój nie widzi graczy z tego.
const other = await open("Zed", "b".repeat(32));
other.send(JSON.stringify({ t: "hello" }));
await wait(400);
assert.deepStrictEqual(lastSnap(other).p, {}, "inny pokój jest pusty");

// Zły nick i zły pokój są odrzucane.
await assert.rejects(open("zły nick!"), /HTTP 400/);
await assert.rejects(open("Eve", "xyz"), /HTTP 400/);

// Wyjście gracza znika z listy członków od razu, bez czekania na czyjąś pozycję (inaczej wiadomości party szły do niego w próżnię).
carol.close();
await wait(1200);
assert.ok(!lastSnap(bob).m.includes("Carol"), "po wyjściu Carol nie ma jej na liście członków");

// Wyjście gracza usuwa jego pozycję.
alice.close();
await wait(1500);
bob.send(JSON.stringify({ t: "pos", x: 5, y: 5, z: 5, d: "overworld" }));
await wait(1200);
assert.ok(!lastSnap(bob).p.Alice, "po wyjściu Alice nie ma w paczce");

// Jeden gracz = jedno party naraz: drugi pokój jest odrzucony z 409 i nagłówkiem z pokojem, w którym gracz już jest.
const hex = () => [...crypto.getRandomValues(new Uint8Array(16))].map((b) => b.toString(16).padStart(2, "0")).join("");
const roomA = hex();
const roomB = hex();
const gina = await open("Gina", roomA);
const hank = await open("Hank", roomA);
await assert.rejects(open("Gina", roomB), /HTTP 409/, "Gina jest w party A, do B nie wejdzie");
// Ten sam pokój (ponowne połączenie) dalej działa.
const gina2 = await open("Gina", roomA);
await wait(200);

// Celowe wyjście: reszta pokoju dostaje "left", a gracz może od razu wejść do innego party.
gina2.send(JSON.stringify({ t: "leave" }));
await wait(400);
assert.ok(hank.messages.some((m) => m.t === "left" && m.name === "Gina"), "Hank dostaje informację, że Gina wyszła");
const gina3 = await open("Gina", roomB);
assert.ok(gina3, "po wyjściu Gina wchodzi do B");

// Samo rozłączenie nie jest ogłaszane jako wyjście z party (gracz może wrócić, np. po zerwaniu sieci).
const before = hank.messages.filter((m) => m.t === "left").length;
hank.close();
const ivan = await open("Ivan", roomA);
const jan = await open("Jan", roomA);
jan.close();
await wait(600);
assert.strictEqual(ivan.messages.filter((m) => m.t === "left").length, 0, "rozłączenie Jana to nie wyjście z party");
for (const ws of [gina, gina3, ivan]) ws.close();

// Zamknięcie gry (rozłączenie bez "away") ogłasza się po czasie łaski, zmiana serwera ("away") nie.
const roomC = "c".repeat(32);
const kim = await open("Kim", roomC);
const lou = await open("Lou", roomC);
const mia = await open("Mia", roomC);
const seen = [];
lou.on("message", (m) => seen.push(m.toString()));
mia.send(JSON.stringify({ t: "away" }));
await new Promise((r) => setTimeout(r, 100));
mia.close();
kim.close();
await new Promise((r) => setTimeout(r, 47_000));
assert.ok(seen.some((m) => m.includes('"left"') && m.includes("Kim")), "Kim zniknął bez away: reszta dostaje left");
assert.ok(!seen.some((m) => m.includes('"left"') && m.includes("Mia")), "Mia zmieniła serwer (away): bez left");
lou.close();

// Zmiana pokoju (kick): stary socket jeszcze żyje, ale po "bye" nie blokuje wejścia do nowego pokoju.
const roomD = "d".repeat(32);
const roomE = "e".repeat(32);
const ned = await open("Ned", roomD);
ned.send(JSON.stringify({ t: "bye" }));
await wait(300);
const ned2 = await open("Ned", roomE);
assert.ok(ned2, "po bye Ned wchodzi do nowego pokoju mimo otwartego starego socketu");
ned.close();
ned2.close();

// A small party gets every position at once, a big one (over 8 players) in batches at most every 500 ms.
for (const [count, direct] of [[4, true], [10, false]]) {
	const party = [];
	for (let i = 0; i < count; i++) party.push(await open(`P${count}_${i}`, String(count).padStart(2, "0").repeat(16)));
	await wait(700);
	const viewer = party[0];
	let worst = 0;
	const from = viewer.messages.length;
	const started = Date.now();
	for (let round = 0; round < 12; round++) {
		const i = 1 + (round % (count - 1));
		const x = 1000 + round;
		const sent = performance.now();
		party[i].send(JSON.stringify({ t: "pos", x, y: 64, z: 0, d: "overworld" }));
		while (lastSnap(viewer)?.p[`P${count}_${i}`]?.[0] !== x) {
			assert.ok(performance.now() - sent < 2000, "the position never came");
			await wait(5);
		}

		worst = Math.max(worst, performance.now() - sent);
		await wait(90);
	}

	const snaps = viewer.messages.slice(from).filter((m) => m.t === "snap").length;
	console.log(`${count} players: worst delay ${Math.round(worst)} ms, ${snaps} packets for 12 positions in ${Date.now() - started} ms`);
	if (direct) assert.ok(worst < 200, "a small party waits for its positions");
	else assert.ok(snaps <= (Date.now() - started) / 500 + 2, "a big party gets too many packets");
	for (const ws of party) ws.close();
}

for (const ws of [bob, other]) ws.close();
console.log("RELAY TESTS OK");
process.exit(0);

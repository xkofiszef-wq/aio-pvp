// Renders tools/icons/*.svg to the 128 px menu icons. Needs Edge or Chrome (path in BROWSER) and ffmpeg.
// Run from the repo root: node tools/icons/render.mjs [id ...]
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, readdirSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { pathToFileURL } from "node:url";

const SRC = "tools/icons/";
const OUT = "src/main/resources/assets/aio_pvp/textures/gui/icons/";
const browser = process.env.BROWSER ?? "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe";
const only = process.argv.slice(2);
const ids = readdirSync(SRC).filter(f => f.endsWith(".svg")).map(f => f.slice(0, -4)).filter(id => !only.length || only.includes(id));
const cols = 13;
const rows = Math.ceil(ids.length / cols);
const dir = mkdtempSync(join(tmpdir(), "kerf-icons-"));
const page = join(dir, "sheet.html");
const sheet = join(dir, "sheet.png");
// A separate <img> per icon keeps the mask ids apart.
// Two tones: module, group and category icons get a soft inside, buttons (tool_) stay outlines.
const svg = id => {
	const source = readFileSync(SRC + id + ".svg", "utf8");
	return Buffer.from(id.startsWith("tool_") ? source : source.replace('fill="none"', 'fill="#fff" fill-opacity=".28"'));
};
const imgs = ids.map(id => `<img src="data:image/svg+xml;base64,${svg(id).toString("base64")}">`).join("");
writeFileSync(page, `<style>body{margin:0;display:grid;grid-template-columns:repeat(${cols},128px)}img{width:128px;height:128px;display:block}</style>${imgs}`);
execFileSync(browser, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1", "--default-background-color=00000000", `--user-data-dir=${join(dir, "profile")}`, `--window-size=${cols * 128},${rows * 128}`, `--screenshot=${sheet}`, pathToFileURL(page).href], { stdio: "ignore", timeout: 60000 });
const split = `[0]split=${ids.length}${ids.map((_, i) => `[s${i}]`).join("")};` + ids.map((_, i) => `[s${i}]crop=128:128:${i % cols * 128}:${Math.floor(i / cols) * 128}[o${i}]`).join(";");
writeFileSync(join(dir, "filter.txt"), split);
execFileSync("ffmpeg", ["-y", "-v", "error", "-i", sheet, "-/filter_complex", join(dir, "filter.txt"), ...ids.flatMap((id, i) => ["-map", `[o${i}]`, "-frames:v", "1", "-pix_fmt", "rgba", OUT + id + ".png"])]);
for (const id of ids) {
	writeFileSync(OUT + id + ".png.mcmeta", '{"texture": {"blur": true, "clamp": true}}\n');
}
console.log(ids.length + " icons");

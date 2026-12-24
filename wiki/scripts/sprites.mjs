// Copies the resource pack PNGs the wiki needs (ADR 0005 §3). No image library.
// Runs before `next build` (npm "prebuild"). Output: wiki/public/sprites/ (git-ignored).
// The pack's folder layout is kept. The wiki stacks, crops and upscales the PNGs in CSS.
//
//   sprites/item/rune/{base,logo,socket,rank}/*.png   Rune layers (components/rune-icon.tsx)
//   sprites/font/jobs.png, sprites/font/rarity.png    8x8 glyph strips (job-icon.tsx, rarity-gem.tsx)
//   sprites/item/<id>.png                             tools, armor, Components, Caches, Rune Codex, locked Job menus
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const tex = path.resolve(root, "../src/main/resources/pack/assets/rune/textures");
const dataDir = path.join(root, "data");
const out = path.join(root, "public", "sprites");

const RARITIES = ["common", "uncommon", "rare", "epic", "legendary"];

const exists = (p) => fs.existsSync(p);
const listJson = (dir) =>
  exists(path.join(dataDir, dir))
    ? fs.readdirSync(path.join(dataDir, dir)).filter((f) => f.endsWith(".json")).sort().map((f) => JSON.parse(fs.readFileSync(path.join(dataDir, dir, f), "utf8")))
    : [];

let count = 0;
function copy(rel) {
  const src = path.join(tex, rel);
  if (!exists(src)) return console.warn(`sprites: missing ${rel}`);
  fs.mkdirSync(path.dirname(path.join(out, rel)), { recursive: true });
  fs.cpSync(src, path.join(out, rel), { recursive: true });
  count++;
}

fs.rmSync(out, { recursive: true, force: true });

copy("item/rune");
copy("font/jobs.png");
copy("font/rarity.png");
copy("font/rarity_cursed.png");

const items = new Set(["rune_codex", "rune_cache_cursed", ...RARITIES.map((r) => `rune_cache_${r}`)]);
for (const dir of ["tools", "armor", "components"]) for (const it of listJson(dir)) items.add(it.id);
for (const job of listJson("jobs")) if (job.status === "planned") items.add(`menu_locked_${job.id}`);
for (const id of [...items].sort()) copy(`item/${id}.png`);

console.log(`sprites: ${count} entries copied to public/sprites/`);

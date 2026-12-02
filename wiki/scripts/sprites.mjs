// Builds every image the wiki needs from the resource pack PNGs (ADR 0005 §3).
// Runs before `next build` (npm "prebuild"). Output: wiki/public/sprites/ (git-ignored).
// Upscaled x8, nearest-neighbour. Names follow the ids of the JSON export (wiki/data/**).
//
//   sprites/runes/<rune or variant id>.png   Rune stone: base + logo (+ socket) + Max Rank numeral
//   sprites/jobs/<job>.png                   white glyph, used as a CSS mask (see components/job-icon.tsx)
//   sprites/jobs/<job>-locked.png            planned Jobs: item/menu_locked_<job>.png, normal image
//   sprites/rarity/<rarity>.png              font/rarity.png gems
//   sprites/items/<id>.png                   tools, armor, Components, Caches, Rune Codex, Rune stones
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import sharp from "sharp";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const tex = path.resolve(root, "../src/main/resources/pack/assets/rune/textures");
const dataDir = path.join(root, "data");
const out = path.join(root, "public", "sprites");
const SCALE = 8;

const RARITIES = ["common", "uncommon", "rare", "epic", "legendary"];
/** Slot of each Job glyph in font/jobs.png ( + slot, see Glyphs.java). */
const JOB_SLOTS = { mining: 0, woodcutting: 1, farming: 4 };

const exists = (p) => fs.existsSync(p);
const readJson = (p) => JSON.parse(fs.readFileSync(p, "utf8"));
const listJson = (dir) =>
  exists(path.join(dataDir, dir))
    ? fs.readdirSync(path.join(dataDir, dir)).filter((f) => f.endsWith(".json")).sort().map((f) => readJson(path.join(dataDir, dir, f)))
    : [];

/** Reads a PNG as raw RGBA, keeping only the first frame of an animated strip (16xN). */
async function load(file) {
  const img = sharp(file);
  const { width, height } = await img.metadata();
  if (height > width) return img.extract({ left: 0, top: 0, width, height: width }).png().toBuffer();
  return img.png().toBuffer();
}

async function save(buf, dest) {
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  const { width, height } = await sharp(buf).metadata();
  await sharp(buf)
    .resize(width * SCALE, height * SCALE, { kernel: sharp.kernel.nearest })
    .png()
    .toFile(dest);
}

let count = 0;
async function emit(buf, rel) {
  await save(buf, path.join(out, rel));
  count++;
}

fs.rmSync(out, { recursive: true, force: true });

// Runes (+ variants)
async function rune(id, rarity, maxRank, logoId) {
  const layers = [await load(path.join(tex, "item/rune/base", `${rarity}.png`))];
  const logoCandidates = [logoId, id, id.replace(/_[^_]+$/, "")];
  const logo = logoCandidates.map((l) => path.join(tex, "item/rune/logo", `${l}.png`)).find(exists);
  if (logo) layers.push(await load(logo));
  const socket = path.join(tex, "item/rune/socket", `${id}.png`);
  if (exists(socket)) layers.push(await load(socket));
  const numeral = maxRank == null ? "1" : maxRank > 1 ? `${maxRank}_max` : null;
  if (numeral) {
    const f = path.join(tex, "item/rune/rank", `${numeral}.png`);
    if (exists(f)) layers.push(await load(f));
  }
  const [first, ...rest] = layers;
  const composed = await sharp(first).composite(rest.map((input) => ({ input }))).png().toBuffer();
  await emit(composed, `runes/${id}.png`);
}

for (const r of listJson("runes")) {
  await rune(r.id, r.rarity, r.maxRank ?? null, r.id);
  for (const v of r.variants ?? []) await rune(v.id, r.rarity, r.maxRank ?? null, r.id);
}

// Jobs: white glyphs from the strip, one PNG each
const jobsStrip = path.join(tex, "font/jobs.png");
const jobMeta = await sharp(jobsStrip).metadata();
const glyph = jobMeta.height;
for (const [job, slot] of Object.entries(JOB_SLOTS)) {
  if ((slot + 1) * glyph > jobMeta.width) continue;
  const buf = await sharp(jobsStrip).extract({ left: slot * glyph, top: 0, width: glyph, height: glyph }).png().toBuffer();
  await emit(buf, `jobs/${job}.png`);
}
for (const job of listJson("jobs")) {
  const locked = path.join(tex, "item", `menu_locked_${job.id}.png`);
  if (exists(locked)) await emit(await load(locked), `jobs/${job.id}-locked.png`);
}

// Rarities
const rarityStrip = path.join(tex, "font/rarity.png");
const rMeta = await sharp(rarityStrip).metadata();
for (const [i, id] of RARITIES.entries()) {
  const buf = await sharp(rarityStrip).extract({ left: i * rMeta.height, top: 0, width: rMeta.height, height: rMeta.height }).png().toBuffer();
  await emit(buf, `rarity/${id}.png`);
}

// Items
const itemIds = new Set(["rune_codex", ...RARITIES.map((r) => `rune_cache_${r}`)]);
for (const dir of ["tools", "armor", "components"]) for (const it of listJson(dir)) itemIds.add(it.id);
for (const id of [...itemIds].sort()) {
  const f = path.join(tex, "item", `${id}.png`);
  if (exists(f)) await emit(await load(f), `items/${id}.png`);
  else console.warn(`sprites: no texture for item ${id}`);
}
for (const r of RARITIES) await emit(await load(path.join(tex, "item/rune/base", `${r}.png`)), `items/rune_stone_${r}.png`);

console.log(`sprites: ${count} images in public/sprites/`);

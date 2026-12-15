import fs from "node:fs";
import path from "node:path";
import { ImageResponse } from "next/og";
import { getRarity } from "./data";
import { SITE_NAME } from "./site";

// Open Graph images, drawn at build time (ADR 0005 §4). Each opengraph-image.tsx sets
// `dynamic = "force-static"`, so `next build` writes a PNG per page: no server at runtime.

export const OG_SIZE = { width: 1200, height: 630 };
export const OG_CONTENT_TYPE = "image/png";

const SPRITES = path.join(process.cwd(), "public", "sprites");

/** Rarity colours from the exported data; a plain grey for pages without a Rarity. */
function accent(rarity?: string): string {
  const colour = rarity ? (getRarity(rarity) as { colour?: string } | undefined)?.colour : undefined;
  return colour ?? "#8a8f98";
}

/**
 * The bytes of public/sprites/<rel>. At `next build` they are on disk. On the Cloudflare Worker
 * the route is rendered again at request time and the disk is empty, so we read the deployed
 * static asset through the ASSETS binding instead (fs alone gave a blank, transparent icon).
 */
async function readSprite(rel: string): Promise<Buffer | undefined> {
  const file = path.join(SPRITES, rel);
  try {
    if (fs.existsSync(file)) return fs.readFileSync(file);
  } catch {
    // no disk on the Worker
  }
  try {
    const { getCloudflareContext } = await import("@opennextjs/cloudflare");
    const { env } = await getCloudflareContext({ async: true });
    const assets = (env as unknown as { ASSETS?: { fetch: (url: string) => Promise<Response> } }).ASSETS;
    if (!assets) return undefined;
    const res = await assets.fetch(`https://assets.local/sprites/${rel}`);
    return res.ok ? Buffer.from(await res.arrayBuffer()) : undefined;
  } catch {
    return undefined;
  }
}

/** A PNG as a data URI plus its height in 16px frames (animated textures are 16xN strips: we show frame 1). */
async function load(rel: string): Promise<{ src: string; frames: number } | undefined> {
  const buf = await readSprite(rel);
  if (!buf) return undefined;
  const frames = Math.max(1, Math.round(buf.readUInt32BE(20) / 16)); // IHDR height
  return { src: `data:image/png;base64,${buf.toString("base64")}`, frames };
}

/** The layers of a sprite that exist, bottom first. */
async function loadLayers(sprite: string[]): Promise<{ src: string; frames: number }[]> {
  const layers = await Promise.all(sprite.map((rel) => load(rel)));
  return layers.filter(Boolean) as { src: string; frames: number }[];
}

/** Geist from the `geist` package. Satori reads ttf/otf/woff, not woff2; without one it uses its default font. */
function loadFont(): { name: string; data: Buffer; weight: 700; style: "normal" }[] {
  try {
    const dir = path.join(process.cwd(), "node_modules", "geist", "dist", "fonts", "geist-sans");
    const files = fs.readdirSync(dir).filter((f) => /\.(ttf|otf|woff)$/.test(f));
    const pick = files.find((f) => /bold/i.test(f)) ?? files.find((f) => /variable/i.test(f)) ?? files[0];
    if (!pick) return [];
    return [{ name: "Geist", data: fs.readFileSync(path.join(dir, pick)), weight: 700, style: "normal" }];
  } catch {
    return [];
  }
}

/** Sprite layers, bottom first. A Rune is composed like the pack: base, logo, socket, Rank numeral. */
export type OgSprite = string[];

export function runeSprite(id: string, rarity: string, maxRank?: number | null): OgSprite {
  const numeral = maxRank == null ? "1" : maxRank > 1 ? `${maxRank}_max` : null;
  return [`item/rune/base/${rarity}.png`, `item/rune/logo/${id}.png`, numeral ? `item/rune/rank/${numeral}.png` : ""].filter(
    Boolean,
  );
}

export const itemSprite = (id: string): OgSprite => [`item/${id}.png`];

const SIZE = 384; // 24 x 16: a whole multiple of the 16x16 source

export async function ogImage({
  title,
  subtitle,
  rarity,
  sprite,
}: {
  title: string;
  subtitle?: string;
  rarity?: string;
  sprite?: OgSprite;
}) {
  const colour = accent(rarity);
  const layers = await loadLayers(sprite ?? []);
  return new ImageResponse(
    (
      <div
        style={{
          width: "100%",
          height: "100%",
          display: "flex",
          alignItems: "center",
          background: "#14161a",
          borderLeft: `24px solid ${colour}`,
          padding: "0 72px",
          fontFamily: "Geist, sans-serif",
          color: "#f4f5f7",
        }}
      >
        {layers.length ? (
          <div style={{ display: "flex", position: "relative", overflow: "hidden", width: SIZE, height: SIZE, marginRight: 64 }}>
            {layers.map(({ src, frames }, i) => (
              // eslint-disable-next-line @next/next/no-img-element
              <img
                key={i}
                src={src}
                width={SIZE}
                height={SIZE * frames}
                style={{ position: "absolute", top: 0, left: 0, imageRendering: "pixelated" }}
              />
            ))}
          </div>
        ) : null}
        <div style={{ display: "flex", flexDirection: "column", flex: 1 }}>
          <div style={{ fontSize: layers.length ? 84 : 110, fontWeight: 700, lineHeight: 1.05 }}>{title}</div>
          {subtitle ? <div style={{ marginTop: 20, fontSize: 38, color: colour }}>{subtitle}</div> : null}
          <div style={{ marginTop: 48, fontSize: 30, color: "#8a8f98" }}>{SITE_NAME}</div>
        </div>
      </div>
    ),
    { ...OG_SIZE, fonts: loadFont() },
  );
}

export const ICON_SIZE = { width: 64, height: 64 };
export const ICON_CONTENT_TYPE = "image/png";

/** Tab icon (favicon): the sprite alone, scaled 4x (a whole number) and kept sharp with CSS. */
export async function iconImage(sprite: OgSprite) {
  let layers = await loadLayers(sprite);
  // No texture yet (e.g. Repair Kit, #483): fall back to the Rune Codex, never a blank tab icon.
  if (!layers.length) layers = await loadLayers(itemSprite("rune_codex"));
  return new ImageResponse(
    (
      <div style={{ display: "flex", position: "relative", overflow: "hidden", width: 64, height: 64 }}>
        {layers.map(({ src, frames }, i) => (
          // eslint-disable-next-line @next/next/no-img-element
          <img
            key={i}
            src={src}
            width={64}
            height={64 * frames}
            style={{ position: "absolute", top: 0, left: 0, imageRendering: "pixelated" }}
          />
        ))}
      </div>
    ),
    ICON_SIZE,
  );
}

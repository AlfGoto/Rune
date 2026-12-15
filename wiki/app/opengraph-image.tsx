import { OG_CONTENT_TYPE, OG_SIZE, itemSprite, ogImage } from "@/lib/og";

// The default image: the Home page and the guide pages (Rarities, Capacity & Ranks, Rune Caches).
export const dynamic = "force-static";
export const size = OG_SIZE;
export const contentType = OG_CONTENT_TYPE;
export const alt = "Rune Wiki";

export default async function Image() {
  return ogImage({
    title: "Rune Wiki",
    subtitle: "Every Job, Rune, tool and armor piece",
    sprite: itemSprite("rune_codex"),
  });
}

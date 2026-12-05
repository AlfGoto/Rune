import { getRune, getRunes } from "@/lib/data";
import { OG_CONTENT_TYPE, OG_SIZE, ogImage, runeSprite } from "@/lib/og";
import { cap } from "@/lib/site";

export const dynamic = "force-static";
export const size = OG_SIZE;
export const contentType = OG_CONTENT_TYPE;
export const alt = "Rune";

export function generateStaticParams() {
  return getRunes().map((r) => ({ id: r.id }));
}

export default async function Image({ params }: { params: Promise<{ id: string }> }) {
  const r = getRune((await params).id);
  if (!r) return ogImage({ title: "Rune" });
  return ogImage({
    title: r.name,
    subtitle: `${cap(r.rarity)} Rune`,
    rarity: r.rarity,
    sprite: runeSprite(r.id, r.rarity, r.maxRank),
  });
}

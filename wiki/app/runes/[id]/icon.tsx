import { getRune, getRunes } from "@/lib/data";
import { ICON_CONTENT_TYPE, ICON_SIZE, iconImage, itemSprite, runeSprite } from "@/lib/og";

export const dynamic = "force-static";
export const size = ICON_SIZE;
export const contentType = ICON_CONTENT_TYPE;

export function generateStaticParams() {
  return getRunes().map((r) => ({ id: r.id }));
}

export default async function Icon({ params }: { params: Promise<{ id: string }> }) {
  const r = getRune((await params).id);
  return iconImage(r ? runeSprite(r.id, r.rarity, r.maxRank) : itemSprite("rune_codex"));
}

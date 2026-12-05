import { getGear, getGearById } from "@/lib/data";
import { OG_CONTENT_TYPE, OG_SIZE, itemSprite, ogImage } from "@/lib/og";
import { cap } from "@/lib/site";

export const dynamic = "force-static";
export const size = OG_SIZE;
export const contentType = OG_CONTENT_TYPE;
export const alt = "Rune gear";

export function generateStaticParams() {
  return getGear().map((g) => ({ id: g.id }));
}

export default async function Image({ params }: { params: Promise<{ id: string }> }) {
  const g = getGearById((await params).id);
  if (!g) return ogImage({ title: "Rune gear" });
  return ogImage({
    title: g.name,
    subtitle: `${cap(g.rarity)} ${g.kind === "tool" ? "Rune Tool" : "Rune Armor"}`,
    rarity: g.rarity,
    sprite: itemSprite(g.id),
  });
}

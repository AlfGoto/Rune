import { getComponentById, getComponents } from "@/lib/data";
import { OG_CONTENT_TYPE, OG_SIZE, itemSprite, ogImage } from "@/lib/og";
import { cap } from "@/lib/site";

export const dynamic = "force-static";
export const size = OG_SIZE;
export const contentType = OG_CONTENT_TYPE;
export const alt = "Component";

export function generateStaticParams() {
  return getComponents().map((c) => ({ id: c.id }));
}

export default async function Image({ params }: { params: Promise<{ id: string }> }) {
  const c = getComponentById((await params).id);
  if (!c) return ogImage({ title: "Component" });
  return ogImage({
    title: c.name,
    subtitle: `${cap(c.rarity)} Component`,
    rarity: c.rarity,
    sprite: itemSprite(c.id),
  });
}

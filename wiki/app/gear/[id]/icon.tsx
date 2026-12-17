import { getGear, getGearById } from "@/lib/data";
import { ICON_CONTENT_TYPE, ICON_SIZE, iconImage, itemSprite } from "@/lib/og";

export const dynamic = "force-static";
export const size = ICON_SIZE;
export const contentType = ICON_CONTENT_TYPE;

export function generateStaticParams() {
  return getGear().map((g) => ({ id: g.id }));
}

export default async function Icon({ params }: { params: Promise<{ id: string }> }) {
  const g = getGearById((await params).id);
  return iconImage(itemSprite(g ? g.id : "rune_codex"));
}

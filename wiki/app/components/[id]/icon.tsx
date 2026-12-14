import { getComponentById, getComponents } from "@/lib/data";
import { ICON_CONTENT_TYPE, ICON_SIZE, iconImage, itemSprite } from "@/lib/og";

export const dynamic = "force-static";
export const size = ICON_SIZE;
export const contentType = ICON_CONTENT_TYPE;

export function generateStaticParams() {
  return getComponents().map((c) => ({ id: c.id }));
}

export default async function Icon({ params }: { params: Promise<{ id: string }> }) {
  const c = getComponentById((await params).id);
  return iconImage(itemSprite(c ? c.id : "rune_codex"));
}

import { ICON_CONTENT_TYPE, ICON_SIZE, iconImage, itemSprite } from "@/lib/og";

// The default tab icon: the Rune Codex. Pages with their own item override it (runes, gear, components).
export const dynamic = "force-static";
export const size = ICON_SIZE;
export const contentType = ICON_CONTENT_TYPE;

export default function Icon() {
  return iconImage(itemSprite("rune_codex"));
}

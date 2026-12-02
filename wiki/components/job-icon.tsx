import { cn } from "@/lib/utils";

/**
 * A Job's icon. Playable Jobs: the white glyph from font/jobs.png (8x8 strip, drawn at 2x) as a CSS mask
 * filled with currentColor, so it follows the text colour in light and dark mode. Planned Jobs: their
 * locked menu item, 16x16. Jobs without a sprite render nothing but keep their space.
 * Glyph slots follow Glyphs.java: mining 0, woodcutting 1, farming 4.
 */
const SLOTS: Record<string, number> = { mining: 0, woodcutting: 1, farming: 4 };
const LOCKED = new Set([
  "adventuring",
  "agility",
  "alchemy",
  "archery",
  "combat",
  "excavation",
  "fishing",
  "ranching",
  "runesmithing",
  "smithing",
]);

export function JobIcon({ id, className }: { id: string; className?: string }) {
  const size = cn("inline-block size-4 shrink-0", className);
  const slot = SLOTS[id];
  if (slot !== undefined) {
    const url = "url(/sprites/font/jobs.png)";
    const pos = `${-slot * 16}px 0`;
    return (
      <span
        aria-hidden
        className={cn(size, "bg-current")}
        style={{
          maskImage: url,
          WebkitMaskImage: url,
          maskSize: "auto 100%",
          WebkitMaskSize: "auto 100%",
          maskPosition: pos,
          WebkitMaskPosition: pos,
          maskRepeat: "no-repeat",
          WebkitMaskRepeat: "no-repeat",
          imageRendering: "pixelated",
        }}
      />
    );
  }
  if (LOCKED.has(id)) {
    return (
      <span
        aria-hidden
        className={size}
        style={{
          backgroundImage: `url(/sprites/item/menu_locked_${id}.png)`,
          backgroundSize: "16px auto",
          backgroundPosition: "0 0",
          backgroundRepeat: "no-repeat",
          imageRendering: "pixelated",
        }}
      />
    );
  }
  return <span aria-hidden className={size} />;
}

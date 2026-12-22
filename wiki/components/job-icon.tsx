import { cn } from "@/lib/utils";

/**
 * A Job's icon. Playable Jobs: the white glyph from font/jobs.png (8x8 strip, drawn at 2x) as a CSS mask
 * filled with currentColor, so it follows the text colour in light and dark mode. Planned Jobs: their
 * locked menu item, 16x16. Jobs without a sprite render nothing but keep their space.
 * `planned` = the Job has status "planned" in the export.
 */
// Glyph slots exist only in Glyphs.java (Java side), so they are listed here by hand.
const SLOTS: Record<string, number> = {
  mining: 0,
  woodcutting: 1,
  excavation: 2,
  agility: 3,
  farming: 4,
  combat: 6,
  archery: 7,
};

export function JobIcon({ id, planned = false, className }: { id: string; planned?: boolean; className?: string }) {
  const size = cn("inline-block size-4 shrink-0", className);
  const slot = SLOTS[id];
  if (!planned && slot !== undefined) {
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
  if (planned) {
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

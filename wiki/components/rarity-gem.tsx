import { RUNE_RARITY_IDS } from "@/lib/rarity-ids";
import { cn } from "@/lib/utils";

// The strip's order: the five Rarities, then Cursed (its own tier, not one of the five).
const GEMS = RUNE_RARITY_IDS;

/** A Rarity gem: one 8x8 box on font/rarity.png (48x8), drawn at 2x (16px) with `background-position`. */
export function RarityGem({ id, className }: { id: string; className?: string }) {
  const i = Math.max(0, GEMS.indexOf(id));
  return (
    <span
      aria-hidden
      className={cn("inline-block size-4 shrink-0", className)}
      style={{
        backgroundImage: "url(/sprites/font/rarity.png)",
        backgroundSize: "auto 100%",
        backgroundPosition: `${-i * 16}px 0`,
        backgroundRepeat: "no-repeat",
        imageRendering: "pixelated",
      }}
    />
  );
}

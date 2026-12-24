import { cn } from "@/lib/utils";

const RARITIES = ["common", "uncommon", "rare", "epic", "legendary"];

/** A Rarity gem: one 8x8 box on font/rarity.png (40x8), drawn at 2x (16px) with `background-position`. */
export function RarityGem({ id, className }: { id: string; className?: string }) {
  // Cursed is not one of the five: its gem is its own image.
  const cursed = id === "cursed";
  const i = Math.max(0, RARITIES.indexOf(id));
  return (
    <span
      aria-hidden
      className={cn("inline-block size-4 shrink-0", className)}
      style={{
        backgroundImage: `url(/sprites/font/rarity${cursed ? "_cursed" : ""}.png)`,
        backgroundSize: "auto 100%",
        backgroundPosition: `${-i * 16}px 0`,
        backgroundRepeat: "no-repeat",
        imageRendering: "pixelated",
      }}
    />
  );
}

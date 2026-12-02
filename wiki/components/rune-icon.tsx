import { cn } from "@/lib/utils";

/**
 * A Rune stone, drawn in CSS from the pack PNGs: base + logo (+ socket) + rank numeral.
 * Native 16x16, scaled by a whole number with `image-rendering: pixelated`.
 * Numeral: Max Rank gold numeral; Rank I numeral if no Max Rank; none if Max Rank is I.
 * Animated textures (16xN strips) show their first frame (`16px auto`). A missing layer draws nothing.
 */
export function RuneIcon({
  id,
  rarity,
  maxRank,
  logo,
  scale = 2,
  className,
}: {
  id: string;
  rarity: string;
  maxRank?: number | null;
  /** Base Rune id when `id` is a variant (the logo is shared). */
  logo?: string;
  scale?: number;
  className?: string;
}) {
  const p = (rel: string) => `url(/sprites/item/rune/${rel}.png)`;
  const numeral = maxRank == null ? "1" : maxRank > 1 ? `${maxRank}_max` : null;
  // CSS stacks the first layer on top, so list top to bottom.
  const layers = [
    numeral && p(`rank/${numeral}`),
    logo && p(`socket/${id}`), // only variants have a socket
    p(`logo/${logo ?? id}`),
    p(`base/${rarity}`),
  ].filter(Boolean) as string[];
  const px = 16 * scale;
  return (
    <span
      aria-hidden
      className={cn("inline-block shrink-0", className)}
      style={{
        width: px,
        height: px,
        backgroundImage: layers.join(", "),
        backgroundSize: `${px}px auto`,
        backgroundPosition: "0 0",
        backgroundRepeat: "no-repeat",
        imageRendering: "pixelated",
      }}
    />
  );
}

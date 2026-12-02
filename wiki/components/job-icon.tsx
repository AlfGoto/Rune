import { cn } from "@/lib/utils";

/**
 * A Job's icon. Playable Jobs: the white glyph as a CSS mask filled with currentColor, so it follows the
 * text colour in light and dark mode. Planned Jobs: their locked menu item as a normal image.
 * Jobs without a sprite render nothing but keep their space, so labels stay aligned.
 */
const MASKED = new Set(["mining", "woodcutting", "farming"]);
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
  if (MASKED.has(id)) {
    const url = `url(/sprites/jobs/${id}.png)`;
    return (
      <span
        aria-hidden
        className={cn(size, "bg-current")}
        style={{
          maskImage: url,
          WebkitMaskImage: url,
          maskSize: "100% 100%",
          WebkitMaskSize: "100% 100%",
          maskRepeat: "no-repeat",
          WebkitMaskRepeat: "no-repeat",
          imageRendering: "pixelated",
        }}
      />
    );
  }
  if (LOCKED.has(id)) {
    // eslint-disable-next-line @next/next/no-img-element
    return <img src={`/sprites/jobs/${id}-locked.png`} alt="" width={16} height={16} className={size} style={{ imageRendering: "pixelated" }} />;
  }
  return <span aria-hidden className={size} />;
}

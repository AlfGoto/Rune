import Link from "next/link";
import { RarityGem } from "@/components/rarity-gem";
import { getJob, getRarity, pageOf, type Ingredient, type Recipe, type Ref, type Source, type Unlock } from "@/lib/data";
import { cn } from "@/lib/utils";

/** "minecraft:chests/ancient_city" or "wither_skeleton_skull" -> "Ancient City" / "Wither Skeleton Skull". */
export function humanize(id: string) {
  const last = id.split(/[:/]/).pop() ?? id;
  return last
    .split("_")
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
    .join(" ");
}

/** A tool, armor or Component sprite from the pack, first frame, whole-multiple scale. */
export function ItemSprite({ id, scale = 2, className }: { id: string; scale?: number; className?: string }) {
  const px = 16 * scale;
  return (
    <span
      aria-hidden
      className={cn("inline-block shrink-0", className)}
      style={{
        width: px,
        height: px,
        backgroundImage: `url(/sprites/item/${id}.png)`,
        backgroundSize: `${px}px auto`,
        backgroundPosition: "0 0",
        backgroundRepeat: "no-repeat",
        imageRendering: "pixelated",
      }}
    />
  );
}

// Full class names so Tailwind sees them.
export const RARITY_TEXT: Record<string, string> = {
  common: "text-rarity-common",
  uncommon: "text-rarity-uncommon",
  rare: "text-rarity-rare",
  epic: "text-rarity-epic",
  legendary: "text-rarity-legendary",
  cursed: "text-rarity-cursed",
};

/** Rarity name in its colour, with its gem. */
export function RarityName({ id }: { id: string }) {
  const name = getRarity(id)?.name ?? humanize(id);
  return (
    <span className={cn("inline-flex items-center gap-1.5 font-medium", RARITY_TEXT[id])}>
      <RarityGem id={id} />
      {name}
    </span>
  );
}

/** A linked gear / Component reference with its sprite. */
export function ItemLink({ id, name, scale = 2, count }: { id: string; name: string; scale?: number; count?: number }) {
  const href = pageOf(id);
  const body = (
    <>
      <ItemSprite id={id} scale={scale} />
      <span>{name}</span>
    </>
  );
  return (
    <span className="inline-flex items-center gap-2">
      {count !== undefined && <span className="font-mono text-muted-foreground">{count}×</span>}
      {href ? (
        <Link href={href} className="inline-flex items-center gap-2 text-link hover:underline">
          {body}
        </Link>
      ) : (
        body
      )}
    </span>
  );
}

export function Facts({ rows }: { rows: [string, React.ReactNode][] }) {
  return (
    <dl className="mt-4 grid grid-cols-1 gap-x-10 sm:grid-cols-2">
      {rows.map(([label, value]) => (
        <div key={label} className="flex items-baseline justify-between gap-4 border-b py-2.5 text-sm">
          <dt className="text-muted-foreground">{label}</dt>
          <dd className="text-right font-medium">{value}</dd>
        </div>
      ))}
    </dl>
  );
}

export function Section({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="mt-12">
      <h2 className="text-xl font-semibold">{title}</h2>
      {children}
    </section>
  );
}

function jobName(id: string) {
  return getJob(id)?.name ?? humanize(id);
}

function sourceText(s: Source) {
  const chance = `${s.chancePercent}%`;
  if (s.via === "fishing") {
    // A rod Blueprint: no Job Level, and the chance is the one of all rod Blueprints together.
    if (s.minJobLevel <= 1) {
      return `Fished up in any Fishing Spot (${chance} of catches give a rod Blueprint)`;
    }
    return `Fished up in any Fishing Spot (${chance} of catches), from ${jobName(s.job)} Level ${s.minJobLevel}`;
  }
  if (s.via === "quest") {
    return `Reward of a Legendary ${jobName(s.job)} Quest (${chance}), from Job Level ${s.minJobLevel}`;
  }
  return `${humanize(s.table)} chests (${chance}), from ${jobName(s.job)} Level ${s.minJobLevel}`;
}

function SourceList({ sources }: { sources: Source[] }) {
  return (
    <ul className="mt-2 list-disc space-y-1 pl-5 text-sm">
      {sources.map((s) => (
        <li key={s.table + s.via}>{sourceText(s)}</li>
      ))}
    </ul>
  );
}

/** "How to get it": Job Level, Blueprint and its sources, or Relic sources. */
export function HowToGet({ unlock, category }: { unlock: Unlock; category?: string }) {
  if (unlock.type === "job_level") {
    return (
      <p className="mt-4 text-sm">
        {category === "fused_relic" ? "Fuse it from two Relics. " : ""}
        Unlocked at <span className="font-medium">{jobName(unlock.job)} Level {unlock.level}</span>.
      </p>
    );
  }
  if (unlock.type === "blueprint") {
    return (
      <div className="mt-4 text-sm">
        <p>
          Needs the <span className="font-medium">Blueprint</span> (its recipe stays unlocked once used). Sources:
        </p>
        <ul className="mt-2 list-disc space-y-1 pl-5">
          {unlock.sources.length === 0 && <li>No source for now</li>}
          {unlock.sources.map((s) => (
            <li key={s.table + s.via}>{sourceText(s)}</li>
          ))}
        </ul>
      </div>
    );
  }
  if (unlock.note) {
    return <p className="mt-4 text-sm">{unlock.note}</p>;
  }
  return (
    <div className="mt-4 text-sm">
      <p>
        A <span className="font-medium">Relic</span>: it cannot be crafted. It can only be found, and only drops for a
        player at the Job Level given for each source. Sources:
      </p>
      <SourceList sources={unlock.sources} />
    </div>
  );
}

function IngredientRow({ ing }: { ing: Ingredient }) {
  return (
    <li className="flex items-center py-2">
      {ing.type === "item" ? (
        <ItemLink id={ing.id} name={ing.name ?? humanize(ing.id)} scale={2} count={ing.count} />
      ) : (
        <span className="inline-flex items-center gap-2">
          <span className="font-mono text-muted-foreground">{ing.count}×</span>
          <span>{humanize(ing.id)}</span>
        </span>
      )}
    </li>
  );
}

export function RecipeList({ recipe }: { recipe: Recipe }) {
  return (
    <>
      <ul className="mt-2 divide-y text-sm">
        {recipe.ingredients.map((ing) => (
          <IngredientRow key={ing.id} ing={ing} />
        ))}
      </ul>
      {recipe.amount > 1 && <p className="mt-2 text-sm text-muted-foreground">Makes {recipe.amount}.</p>}
    </>
  );
}

export function RefRow({ label, refs }: { label: string; refs: Ref[] }) {
  if (refs.length === 0) return null;
  return (
    <div className="mt-4">
      <h3 className="text-sm text-muted-foreground">{label}</h3>
      <ul className="mt-2 flex flex-wrap gap-x-6 gap-y-2 text-sm">
        {refs.map((r) => (
          <li key={r.id}>
            <ItemLink id={r.id} name={r.name} scale={2} />
          </li>
        ))}
      </ul>
    </div>
  );
}

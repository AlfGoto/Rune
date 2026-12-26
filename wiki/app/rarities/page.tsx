import type { Metadata } from "next";
import Link from "next/link";
import { ItemSprite, RarityName } from "@/components/gear-parts";
import { RuneIcon } from "@/components/rune-icon";
import { getCursed, getGear, getRarities, getRunes } from "@/lib/data";
import { guideMeta } from "@/lib/seo";

export const metadata: Metadata = guideMeta(
  "/rarities",
  "Common, Uncommon, Rare, Epic and Legendary: what a Rarity changes for Runes, tools, armor, Caches and Quests.",
);

// Hand-written, no numbers: every number on the page comes from the JSON.
const SENTENCE: Record<string, string> = {
  common: "The starting point. Cheap gear and simple Runes, everywhere in the early game.",
  uncommon: "A real step up. Better tools, more room for Runes and the first useful effects.",
  rare: "Strong gear and Runes. Tools mine like diamond and hold a full Loadout.",
  epic: "Late-game gear and powerful Runes.",
  legendary: "Game-changing effects. The best gear, the biggest Caches and the hardest Quests.",
};

function Caption({ children }: { children: React.ReactNode }) {
  return <span className="mt-1 text-center text-xs text-muted-foreground">{children}</span>;
}

export default function RaritiesPage() {
  const rarities = getRarities();
  const cursed = getCursed();
  const runes = getRunes();
  const tools = getGear().filter((g) => g.kind === "tool" && g.toolType === "pickaxe");

  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">Rarities</h1>
      <p className="mt-3 max-w-2xl text-base text-muted-foreground">
        Five Rarities, from Common to Legendary. Runes, Rune Tools, Rune Armor, Rune Caches and Quests all use them.
      </p>

      <div className="mt-10 divide-y border-y">
        {rarities.map((r) => {
          const rune = runes.find((x) => x.rarity === r.id && x.maxRank != null);
          const tool = tools.find((t) => t.rarity === r.id && t.category === "standard") ?? tools.find((t) => t.rarity === r.id);
          return (
            <section key={r.id} className="grid gap-6 py-6 md:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
              <div>
                <h2 className="text-xl font-semibold">
                  <RarityName id={r.id} />
                </h2>
                <p className="mt-2 text-sm text-muted-foreground">{SENTENCE[r.id]}</p>
                <div className="mt-5 flex items-start gap-8">
                  {rune && (
                    <div className="flex flex-col items-center">
                      <RuneIcon id={rune.id} rarity={r.id} maxRank={rune.maxRank} scale={3} />
                      <Caption>Rune</Caption>
                    </div>
                  )}
                  <div className="flex flex-col items-center">
                    <ItemSprite id={`rune_cache_${r.id}`} scale={3} />
                    <Caption>Rune Cache</Caption>
                  </div>
                  {tool && (
                    <div className="flex flex-col items-center">
                      <Link href={`/gear/${tool.id}`} className="flex flex-col items-center text-link hover:underline">
                        <ItemSprite id={tool.id} scale={3} />
                        <Caption>{tool.name}</Caption>
                      </Link>
                    </div>
                  )}
                </div>
              </div>
              <dl className="grid grid-cols-1 content-start sm:grid-cols-2 sm:gap-x-8">
                {[
                  ["Tool Capacity", r.toolCapacity],
                  ["Harvest Tier", r.harvestTier.charAt(0).toUpperCase() + r.harvestTier.slice(1)],
                  ["Armor ≈", `${r.armorPoints} points`],
                  ["Quests", `Job Lv ${r.questTierMinJobLevel}+`],
                ].map(([label, value]) => (
                  <div key={label} className="flex items-baseline justify-between gap-4 border-b py-2.5 text-sm last:border-b-0 sm:[&:nth-last-child(2)]:border-b-0">
                    <dt className="text-muted-foreground">{label}</dt>
                    <dd className="font-mono">{value}</dd>
                  </div>
                ))}
              </dl>
            </section>
          );
        })}
      </div>

      <section className="mt-10">
        <h2 className="text-xl font-semibold">
          <RarityName id={cursed.id} />
        </h2>
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          Its own tier, outside the five Rarities. A Cursed Rune only comes from a Cursed Cache, which always gives
          one, at Rank 1. It never comes from another Cache, fishing, a Quest or Transmutation. It costs{" "}
          {cursed.runeCost} Capacity at every Rank.{" "}
          <Link href="/cursed-runes" className="text-link hover:underline">
            All Cursed Runes
          </Link>
          .
        </p>
        <div className="mt-5 flex flex-col items-start">
          <ItemSprite id="rune_cache_cursed" scale={3} />
          <Caption>Cursed Cache</Caption>
        </div>
      </section>

      <div className="mt-10 rounded-lg bg-muted p-6 text-sm">
        <ul className="space-y-3">
          <li>
            <span className="font-medium">A Cache does not guarantee its Rarity.</span> A Legendary Rune Cache can give
            several Epic Runes instead of one Legendary one. See{" "}
            <Link href="/rune-caches" className="text-link hover:underline">
              Rune Caches
            </Link>
            .
          </li>
          <li>
            <span className="font-medium">Relics stay Legendary.</span> A Relic and a Fused Relic have no higher
            Rarity: they are just stronger and harder to get.
          </li>
          <li>
            <span className="font-medium">Rarity sets the Capacity Cost of a Rune.</span> A rarer Rune costs more
            Capacity. See{" "}
            <Link href="/capacity-and-ranks" className="text-link hover:underline">
              Capacity &amp; Ranks
            </Link>
            .
          </li>
        </ul>
      </div>
    </>
  );
}

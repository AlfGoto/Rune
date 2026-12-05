import type { Metadata } from "next";
import Link from "next/link";
import { RarityName, Section } from "@/components/gear-parts";
import { getCapacity, getGear, getRune } from "@/lib/data";
import { guideMeta } from "@/lib/seo";

export const metadata: Metadata = guideMeta(
  "/capacity-and-ranks",
  "How much a player, a tool or an armor piece can hold, what a Rune costs, and how Ranks and Stacking work.",
);

const th = "py-2 pr-6 text-left text-xs font-medium text-muted-foreground";
const td = "py-2.5 pr-6 font-mono";

export default function CapacityPage() {
  const cap = getCapacity();
  const { player } = cap;

  const levelsToMax = Math.ceil((player.max - player.base) / player.perAccountLevel);
  const sampleLevels = [1, 5, 10, 20].filter((l) => l < levelsToMax).concat(levelsToMax);
  const playerCapacity = (level: number) => Math.min(player.max, player.base + player.perAccountLevel * level);

  const ranks = [1, 2, 3, 4, 5];
  const cost = (base: number, rank: number) => base + cap.runeCostPerRank * (rank - 1);

  // Stacking example: the Smelt Rune at its top Rank plus the smelt chance of the Worldpick Trait.
  const smelt = getRune("smelt");
  const smeltTop = smelt?.ranks[smelt.ranks.length - 1];
  const worldpick = getGear().find((g) => g.id === "worldpick");
  const traitChance = Number(worldpick?.trait.description.match(/(\d+)% smelt chance/)?.[1]);
  const total = (smeltTop?.value ?? 0) + traitChance;
  const example = smelt && smeltTop?.value != null && worldpick && traitChance > 0 && total > 100;

  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">Capacity &amp; Ranks</h1>
      <p className="mt-3 max-w-2xl text-base text-muted-foreground">
        Capacity is a budget. Every installed Rune uses some of it. A Rune costs more when it is rarer or has a higher
        Rank.
      </p>

      <Section title="Player Capacity">
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          Your Account Level sets how much Capacity you have for Player Runes. It starts at {player.base}, grows by{" "}
          {player.perAccountLevel} per Account Level, and stops at {player.max} (Account Level {levelsToMax}).
        </p>
        <table className="mt-4 text-sm">
          <thead>
            <tr className="border-b">
              <th className={th}>Account Level</th>
              <th className={th}>Player Capacity</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {sampleLevels.map((l) => (
              <tr key={l}>
                <td className={td}>{l}</td>
                <td className={td}>{playerCapacity(l)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Section>

      <Section title="Tool and armor Capacity">
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          A Rune Tool or Rune Armor piece gets its Capacity from its Rarity. Its Trait can raise or lower it. A Rune
          Tool also earns <span className="font-medium text-foreground">Mastery</span>: +1 Capacity for every{" "}
          {cap.pickaxeMasteryActions} ores mined with a pickaxe, or {cap.axeMasteryActions} logs cut with an axe, up to the
          maximum below. Rune Armor has no Mastery.
        </p>
        <table className="mt-4 text-sm">
          <thead>
            <tr className="border-b">
              <th className={th}>Rarity</th>
              <th className={th}>Base Capacity</th>
              <th className={th}>Mastery bonus (max)</th>
              <th className={th}>Tool total</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {cap.rarities.map((r) => (
              <tr key={r.id}>
                <td className="py-2.5 pr-6">
                  <RarityName id={r.id} />
                </td>
                <td className={td}>{r.toolCapacity}</td>
                <td className={td}>+{r.masteryMaxBonus}</td>
                <td className={td}>{r.toolCapacity + r.masteryMaxBonus}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Section>

      <Section title="Capacity Cost of a Rune">
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          The cost depends on the Rune&apos;s Rarity and its Rank. Each Rank above 1 adds {cap.runeCostPerRank}.
        </p>
        <table className="mt-4 text-sm">
          <thead>
            <tr className="border-b">
              <th className={th}>Rarity</th>
              {ranks.map((r) => (
                <th key={r} className={th}>
                  Rank {r}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y">
            {cap.rarities.map((r) => (
              <tr key={r.id}>
                <td className="py-2.5 pr-6">
                  <RarityName id={r.id} />
                </td>
                {ranks.map((k) => (
                  <td key={k} className={td}>
                    {cost(r.runeCostRank1, k)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </Section>

      <Section title="Ranking up">
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          Combine <span className="font-medium text-foreground">3 identical Runes of Rank N</span> at a smithing table
          to get one Rune of Rank N+1. Each Rune has its own Max Rank. Some have none and can be ranked up for ever.
          A higher Rank is stronger, but costs more Capacity.
        </p>
      </Section>

      <Section title="Stacking">
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          When the same effect comes from several places (a Trait and a Rune, or Runes in different Loadouts), the
          values add up. A chance can go above 100%: every full 100% is a guaranteed trigger, and the rest is the chance
          of one more.
        </p>
        {example && (
          <p className="mt-3 max-w-2xl text-sm">
            <span className="font-medium">Example:</span> {smelt.name} at Rank {smelt.ranks.length} gives {smeltTop.value}%
            to smelt. A{" "}
            <Link href="/gear/worldpick" className="text-link hover:underline">
              {worldpick.name}
            </Link>{" "}
            adds {traitChance}% from its Trait. That is {total}%: the pickaxe always smelts once, and has a {total - 100}%
            chance to smelt the result again.
          </p>
        )}
        <p className="mt-3 max-w-2xl text-sm text-muted-foreground">
          Silk Touch is the exception. It is on or off, and it turns off the Runes that change drops (Fortune, Smelt,
          Ore Bloom) on its tool.
        </p>
      </Section>

      <Section title="Loadout">
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          A Loadout is the set of Runes installed on a player, a tool or an armor piece. You can change it at any time.
          It never holds the same Rune twice: to get more of an effect, rank the Rune up. Open a tool&apos;s or armor&apos;s
          Loadout by right-clicking it in your inventory. See{" "}
          <Link href="/rarities" className="text-link hover:underline">
            Rarities
          </Link>{" "}
          for what each Rarity gives.
        </p>
      </Section>
    </>
  );
}

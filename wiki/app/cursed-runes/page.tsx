import type { Metadata } from "next";
import Link from "next/link";
import { ItemSprite, RarityName, Section, humanize } from "@/components/gear-parts";
import { RuneIcon } from "@/components/rune-icon";
import { getCursed, getCursedData, getRunes } from "@/lib/data";
import { guideMeta } from "@/lib/seo";

export const metadata: Metadata = guideMeta(
  "/cursed-runes",
  "Every Cursed Rune: huge power, real price. Their numbers at each Rank, the curse lock, and where to find Cursed Caches.",
);

const th = "py-2 pr-4 text-left text-xs font-medium text-muted-foreground align-bottom";
const td = "py-2.5 pr-4 align-top";

const num = (n: number) => String(Number(n.toFixed(1)));

/** "minecraft:chests/stronghold_library" -> "Stronghold library chest". */
function placeName(table: string) {
  const s = humanize(table.replace(/^.*\//, "").replace(/_chest$/, ""));
  return `${s} chest`;
}

export default function CursedRunesPage() {
  const cursed = getCursed();
  const data = getCursedData();
  const runes = getRunes()
    .filter((r) => r.rarity === cursed.id)
    .sort((a, b) => a.name.localeCompare(b.name));
  const maxRanks = Math.max(1, ...runes.map((r) => r.ranks.length));
  const { lock, altar } = data;

  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">Cursed Runes</h1>
      <p className="mt-3 max-w-2xl text-base text-muted-foreground">
        Huge power, real price. Every <RarityName id={cursed.id} /> Rune gives a big bonus and takes something back,
        and the price grows with the Rank as much as the power.
      </p>

      <Section title="Every Cursed Rune">
        <div className="mt-4 overflow-x-auto">
          <table className="w-full min-w-[40rem] text-sm">
            <thead>
              <tr className="border-b">
                <th className={th}>Rune</th>
                <th className={th}>Fits</th>
                <th className={th}>Rank</th>
                <th className={th}>Power</th>
                <th className={th}>Price</th>
              </tr>
            </thead>
            <tbody>
              {runes.map((r) =>
                r.ranks.map((rank, i) => (
                  <tr key={`${r.id}-${rank.rank}`} className={i === r.ranks.length - 1 ? "border-b" : ""}>
                    {i === 0 && (
                      <>
                        <td className={td} rowSpan={r.ranks.length}>
                          <Link href={`/runes/${r.id}`} className="flex items-center gap-2 font-medium hover:underline">
                            <RuneIcon id={r.id} rarity={r.rarity} maxRank={r.maxRank ?? null} scale={2} />
                            {r.name}
                          </Link>
                        </td>
                        <td className={td} rowSpan={r.ranks.length}>
                          {r.fits.map(humanize).join(", ")}
                        </td>
                      </>
                    )}
                    <td className={`${td} font-mono`}>{rank.rank}</td>
                    <td className={td}>{rank.power ?? rank.description}</td>
                    <td className={`${td} text-muted-foreground`}>{rank.price ?? ""}</td>
                  </tr>
                )),
              )}
            </tbody>
          </table>
        </div>
        <p className="mt-3 max-w-2xl text-xs text-muted-foreground">
          {runes.length} Cursed Runes, up to {maxRanks} Ranks. Three identical ones rank up at the smithing table,
          like every Rune.
        </p>
      </Section>

      <Section title="The rules">
        <ul className="mt-3 max-w-2xl list-disc space-y-2 pl-5 text-sm">
          <li>
            <span className="font-medium">The curse locks.</span> Once installed, a Cursed Rune can&apos;t be removed
            for {num(lock.days)} Minecraft days ({num(lock.minutes)} minutes). Sleeping makes it shorter: the night you
            skip counts. The menu shows the time left.
          </li>
          <li>
            <span className="font-medium">Always {cursed.runeCost} Capacity,</span> at every Rank. The curse is the
            price.
          </li>
          <li>
            <span className="font-medium">The price can&apos;t be cancelled.</span> A malus in % is applied last and
            multiplies the result: +100% Attack Speed from Runes and a -50% curse leaves you at x1, not +50%. Several
            curses multiply too.
          </li>
          <li>
            <span className="font-medium">No limit.</span> Several Cursed Runes can sit on one item, never the same one
            twice.
          </li>
        </ul>
      </Section>

      <Section title="Where to find Cursed Caches">
        <div className="mt-3 flex items-center gap-4">
          <ItemSprite id="rune_cache_cursed" scale={3} />
          <p className="max-w-2xl text-sm text-muted-foreground">
            A Cursed Cache always gives one Cursed Rune, at Rank 1, and nothing else. No Job Level is needed. See{" "}
            <Link href="/rune-caches" className="text-link hover:underline">
              Rune Caches
            </Link>{" "}
            and{" "}
            <Link href="/rarities" className="text-link hover:underline">
              Rarities
            </Link>
            .
          </p>
        </div>
        <div className="mt-4 overflow-x-auto">
          <table className="w-full max-w-xl text-sm">
            <thead>
              <tr className="border-b">
                <th className={th}>Place</th>
                <th className={th}>Chance</th>
              </tr>
            </thead>
            <tbody>
              {data.chests.map((c) => (
                <tr key={c.table} className="border-b">
                  <td className={td}>{placeName(c.table)}</td>
                  <td className={`${td} font-mono`}>{num(c.chancePercent)}%</td>
                </tr>
              ))}
              <tr className="border-b">
                <td className={td}>The Wither</td>
                <td className={td}>Always one</td>
              </tr>
              <tr className="border-b">
                <td className={td}>Cursed Altar</td>
                <td className={td}>Always one, for each player who took part</td>
              </tr>
            </tbody>
          </table>
        </div>

        <h3 className="mt-8 text-base font-semibold">The Cursed Altar</h3>
        <ul className="mt-3 max-w-2xl list-disc space-y-2 pl-5 text-sm">
          <li>
            It appears <span className="font-medium">at night in the Overworld, far from spawn</span> (Danger Level{" "}
            {num(altar.minDanger)} or more), on the surface near a player. About 1 night in{" "}
            {num(100 / altar.nightChancePercent)}. It is gone at dawn, unless a fight is on.
          </li>
          <li>It is only shown: no block of the world changes. A dark red light shows it from far.</li>
          <li>
            <span className="font-medium">Right-click it: it takes {num(altar.healthCostPercent)}% of your health</span>{" "}
            and wakes {altar.waveCount} waves of mobs ({altar.waveSizes.join(", ")} mobs), stronger than the spot&apos;s
            Danger Level: +{num(altar.healthBonusPercent)}% health, +{num(altar.damageBonusPercent)}% damage.
          </li>
          <li>Other players can join before the last wave: right-click, same price.</li>
          <li>
            Kill every wave: each player who paid and is alive gets a Cursed Cache. If everyone is dead or gone (more
            than {num(altar.leaveDistance)} blocks away), the altar breaks and gives nothing.
          </li>
          <li>The mobs of the altar give no Job XP, no loot and no Cache: no farm.</li>
        </ul>
      </Section>
    </>
  );
}

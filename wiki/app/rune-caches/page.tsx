import type { Metadata } from "next";
import Link from "next/link";
import { ItemSprite, RarityName, Section, humanize } from "@/components/gear-parts";
import { getCaches, getCursed, getJob, getRarities, getRunes } from "@/lib/data";
import { guideMeta } from "@/lib/seo";

export const metadata: Metadata = guideMeta(
  "/rune-caches",
  "Where Rune Caches come from, what is inside, and how their Rarity changes the odds.",
);

const th = "py-2 pr-6 text-left text-xs font-medium text-muted-foreground";
const td = "py-2.5 pr-6 font-mono";

/** One line for a non-Rune loot entry. */
function otherName(kind: string, amount?: number) {
  if (kind === "job_xp") return `${amount} Job XP`;
  if (kind === "account_xp") return `${amount} Account XP`;
  if (kind === "reroll_token") return `${amount} Reroll Token${amount === 1 ? "" : "s"}`;
  return null;
}

const pct = (n: number) => `${Number(n.toFixed(1))}%`;

export default function RuneCachesPage() {
  const caches = getCaches();
  const rarities = getRarities();
  const cursed = getCursed();
  const cursedRunes = getRunes().filter((r) => r.rarity === cursed.id);
  const { dropRule, milestoneRule } = caches;
  const rarityName = (id: string) => rarities.find((r) => r.id === id)?.name ?? humanize(id);

  const runeEntries = caches.entries.map((e, i) => ({ e, i })).filter(({ e }) => e.kind === "rune");
  const otherEntries = caches.entries.map((e, i) => ({ e, i })).filter(({ e }) => otherName(e.kind, e.amount));
  const milestones = Object.entries(milestoneRule.table).sort((a, b) => Number(a[0]) - Number(b[0]));
  const jobs = Object.entries(dropRule.perJob).sort((a, b) => a[0].localeCompare(b[0]));

  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">Rune Caches</h1>
      <p className="mt-3 max-w-2xl text-base text-muted-foreground">
        A Rune Cache is a sealed item with a random reward, usually Runes. You open it whenever you want.
      </p>
      <div className="mt-6 flex items-end gap-5">
        {rarities.map((r) => (
          <ItemSprite key={r.id} id={`rune_cache_${r.id}`} scale={3} />
        ))}
      </div>

      <Section title="Where Caches drop">
        <ul className="mt-3 max-w-2xl list-disc space-y-2 pl-5 text-sm">
          <li>
            <span className="font-medium">Jobs.</span> A Job Action can drop a {rarityName(dropRule.dropRarity)} Cache.
            The chance is {dropRule.percentPerJobXp}% for each Job XP the action gives, kept between a minimum and a
            maximum for each Job (below). A Cache from a Job leans towards that Job&apos;s Runes.
          </li>
          <li>
            <span className="font-medium">Milestones.</span> Some Job Levels give a Cache for sure:{" "}
            {milestones.map(([level, r], i) => (
              <span key={level}>
                {i > 0 && ", "}Level {level} ({rarityName(r)})
              </span>
            ))}
            . After that, every {milestoneRule.epicEvery} levels gives an Epic Cache, and every{" "}
            {milestoneRule.legendaryEvery} levels a Legendary one.
          </li>
          <li>
            <span className="font-medium">Chest loot and villager trades.</span> They give Caches where vanilla
            Minecraft would give enchanted books.
          </li>
          <li>
            <span className="font-medium">Quests.</span> A Quest can give a Cache as its reward.
          </li>
        </ul>
        <table className="mt-5 text-sm">
          <thead>
            <tr className="border-b">
              <th className={th}>Job</th>
              <th className={th}>Lowest chance per action</th>
              <th className={th}>Highest chance per action</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {jobs.map(([id, v]) => (
              <tr key={id}>
                <td className="py-2.5 pr-6">
                  <Link href={`/jobs/${id}`} className="text-link hover:underline">
                    {getJob(id)?.name ?? humanize(id)}
                  </Link>
                </td>
                <td className={td}>{v.minChancePercent}%</td>
                <td className={td}>{v.maxChancePercent}%</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Section>

      <Section title="What is inside">
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          Every Cache rolls the same loot table. Its Rarity only changes the odds and how many times it rolls. These are
          the Rune odds for each roll, by Cache Rarity.
        </p>
        <table className="mt-4 text-sm">
          <thead>
            <tr className="border-b">
              <th className={th}>Cache</th>
              <th className={th}>Rolls</th>
              {runeEntries.map(({ e }) => (
                <th key={e.runeRarity} className={th}>
                  {rarityName(e.runeRarity ?? "")} Rune
                </th>
              ))}
              {otherEntries.map(({ e }) => (
                <th key={e.kind} className={th}>
                  {otherName(e.kind, e.amount)}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y">
            {caches.rarities.map((c) => (
              <tr key={c.id}>
                <td className="py-2.5 pr-6">
                  <RarityName id={c.id} />
                </td>
                <td className={td}>{c.rolls}</td>
                {[...runeEntries, ...otherEntries].map(({ i }) => (
                  <td key={i} className={td}>
                    {pct(c.odds[i].chancePercent)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
        <p className="mt-4 max-w-2xl text-sm text-muted-foreground">
          A higher Cache Rarity pushes the odds towards rarer Runes and adds rolls. So a Legendary Cache can give
          several Epic Runes instead of one Legendary Rune. The Cache&apos;s Rarity does not guarantee the Rarity of what is
          inside. A Cache from a Job picks that Job&apos;s Runes {pct(dropRule.jobBias * 100)} of the time, and general
          Runes the rest.
        </p>
      </Section>

      <Section title="The Cursed Cache">
        <div className="mt-3 flex items-center gap-4">
          <ItemSprite id="rune_cache_cursed" scale={3} />
          <p className="max-w-2xl text-sm text-muted-foreground">
            The <RarityName id={cursed.id} /> Cache is apart from the five above. It never drops from a Job Action or a
            Level milestone, and it has no odds: it always gives one Cursed Rune at Rank 1, and nothing else. There are{" "}
            {cursedRunes.length} Cursed Runes. See{" "}
            <Link href="/cursed-runes" className="text-link hover:underline">
              the Cursed Runes page
            </Link>
            , with where to find Cursed Caches
            .
          </p>
        </div>
      </Section>

      <Section title="The Cache reel">
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          Opening a Cache shows a spinning reel. Items of random Rarities scroll under a pointer and slow down. The reel
          stops on the best Rarity among your loot, lights up in its colour and shows every reward. The loot is decided
          before the reel starts, so closing it early still gives you everything.
        </p>
      </Section>
    </>
  );
}

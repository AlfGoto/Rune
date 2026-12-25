import Link from "next/link";
import { notFound } from "next/navigation";
import type { Metadata } from "next";
import { JobIcon } from "@/components/job-icon";
import { RarityGem } from "@/components/rarity-gem";
import { RuneIcon } from "@/components/rune-icon";
import { JsonLd } from "@/components/json-ld";
import { getJobs, getRune, getRunes, type Rune } from "@/lib/data";
import { breadcrumbJsonLd, runeMeta } from "@/lib/seo";

export function generateStaticParams() {
  return getRunes().map((r) => ({ id: r.id }));
}

type Props = { params: Promise<{ id: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  return runeMeta((await params).id);
}

// Full class names so Tailwind can see them.
const RARITY_TEXT: Record<string, string> = {
  common: "text-rarity-common",
  uncommon: "text-rarity-uncommon",
  rare: "text-rarity-rare",
  epic: "text-rarity-epic",
  legendary: "text-rarity-legendary",
  cursed: "text-rarity-cursed",
};

const cap = (s: string) => s.charAt(0).toUpperCase() + s.slice(1);
const label = (s: string) => cap(s.replace(/_/g, " "));

export default async function RunePage({ params }: Props) {
  const rune = getRune((await params).id);
  if (!rune) notFound();

  const jobs = getJobs();
  const jobOf = (id: string) => jobs.find((j) => j.id === id);
  const hasMax = rune.maxRank != null;
  const isActive = rune.kind === "active";
  const rows = hasMax ? rune.ranks : rune.ranks.slice(0, 10);
  const first = rune.ranks[0];
  const hasDesc = !!first?.description;
  const variants = rune.variants ?? [];
  const related = getRunes()
    .filter((r) => r.id !== rune.id && r.rarity === rune.rarity && r.jobs.some((j) => rune.jobs.includes(j)))
    .slice(0, 6);
  const cacheRarity = rune.sources.cacheRarity;

  const firstJob = jobOf(rune.jobs[0] ?? "");

  return (
    <>
      <JsonLd
        data={breadcrumbJsonLd([
          ...(firstJob ? [{ name: firstJob.name, path: `/jobs/${firstJob.id}` }] : []),
          { name: rune.name, path: `/runes/${rune.id}` },
        ])}
      />
      <div className="flex items-center gap-4">
        <RuneIcon id={rune.id} rarity={rune.rarity} maxRank={rune.maxRank} scale={3} />
        <div>
          <h1 className="text-[32px] font-semibold leading-tight tracking-[-0.02em]">{rune.name}</h1>
          <p className="mt-1 flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-muted-foreground">
            <span className={`inline-flex items-center gap-1.5 font-medium ${RARITY_TEXT[rune.rarity] ?? ""}`}>
              <RarityGem id={rune.rarity} />
              {cap(rune.rarity)}
            </span>
            <span>{isActive ? "Active" : "Passive"}</span>
            {rune.jobs.map((id) => (
              <Link key={id} href={`/jobs/${id}`} className="inline-flex items-center gap-1.5 text-link hover:underline">
                <JobIcon id={id} planned={jobOf(id)?.status === "planned"} />
                {jobOf(id)?.name ?? label(id)}
              </Link>
            ))}
          </p>
        </div>
      </div>

      {hasDesc ? <p className="mt-6 max-w-xl text-base">{first.description}</p> : null}

      <h2 className="mt-10 text-xl font-semibold">Ranks</h2>
      <div className="mt-4 overflow-x-auto">
        <table className="w-full min-w-[480px] border-collapse text-sm">
          <thead>
            <tr className="border-b border-border text-left text-muted-foreground">
              <th className="py-2 pr-4 font-medium">Rank</th>
              <th className="py-2 pr-4 font-medium">Value</th>
              {hasDesc ? <th className="py-2 pr-4 font-medium">Effect</th> : null}
              <th className="py-2 pr-4 font-medium">Capacity Cost</th>
              {isActive ? <th className="py-2 font-medium">Cooldown</th> : null}
            </tr>
          </thead>
          <tbody>
            {rows.map((r) => {
              const isMax = hasMax && r.rank === rune.maxRank;
              return (
                <tr key={r.rank} className="border-b border-border" style={isMax ? { fontWeight: 600 } : undefined}>
                  <td className="py-2 pr-4 font-mono">
                    {r.rank}
                    {isMax ? <span className="ml-2 font-sans text-xs text-muted-foreground">Max Rank</span> : null}
                  </td>
                  <td className="py-2 pr-4 font-mono">{r.value}</td>
                  {hasDesc ? <td className="py-2 pr-4">{r.description}</td> : null}
                  <td className="py-2 pr-4 font-mono">{r.capacityCost}</td>
                  {isActive ? <td className="py-2 font-mono">{r.cooldownSeconds ?? 0} s</td> : null}
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      {!hasMax ? (
        <p className="mt-3 text-sm text-muted-foreground">
          This Rune has no Max Rank. Ranks 1–10 are shown; it keeps growing after that.
        </p>
      ) : null}

      <h2 className="mt-10 text-xl font-semibold">Fits</h2>
      <p className="mt-3 text-sm">{rune.fits.length ? rune.fits.map(label).join(", ") : "Player"}</p>

      <h2 className="mt-10 text-xl font-semibold">How to get it</h2>
      <p className="mt-3 max-w-xl text-sm">
        {cacheRarity === "cursed" ? (
          <>
            <strong>Only from a Cursed Cache.</strong>{" "}
          </>
        ) : cacheRarity ? (
          <>
            Open <span className="capitalize">{cacheRarity}</span> Rune Caches
            {rune.jobs.length ? ` of ${rune.jobs.map((j) => jobOf(j)?.name ?? label(j)).join(" or ")}` : ""}.{" "}
          </>
        ) : null}
        Combine 3 of the same Rank at a smithing table to make the next Rank. See{" "}
        <Link href="/capacity-and-ranks" className="text-link hover:underline">
          Capacity &amp; Ranks
        </Link>
        .
      </p>

      {variants.length ? (
        <>
          <h2 className="mt-10 text-xl font-semibold">Variants</h2>
          <ul className="mt-4 grid grid-cols-1 gap-x-6 gap-y-3 sm:grid-cols-2 md:grid-cols-3">
            {variants.map((v) => (
              <li key={v.id} className="flex items-center gap-3">
                <RuneIcon id={v.id} logo={rune.id} rarity={rune.rarity} maxRank={rune.maxRank} scale={2} />
                <span>
                  <span className="block text-sm font-medium">{v.name}</span>
                  <span className="block text-xs text-muted-foreground">
                    {label(v.subjectType)} · {v.fits.map(label).join(", ")}
                  </span>
                </span>
              </li>
            ))}
          </ul>
        </>
      ) : null}

      {related.length ? (
        <>
          <h2 className="mt-10 text-xl font-semibold">Related</h2>
          <ul className="mt-4 flex flex-wrap gap-x-6 gap-y-2">
            {related.map((r: Rune) => (
              <li key={r.id}>
                <Link href={`/runes/${r.id}`} className="inline-flex items-center gap-2 text-link hover:underline">
                  <RuneIcon id={r.id} rarity={r.rarity} maxRank={r.maxRank} scale={2} />
                  {r.name}
                </Link>
              </li>
            ))}
          </ul>
        </>
      ) : null}
    </>
  );
}

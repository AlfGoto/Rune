import type { Metadata } from "next";
import Link from "next/link";
import { BrowseTable, type BrowseRow } from "@/components/browse-table";
import { getJobs, getRuneJobs, getRunes, runeOrder } from "@/lib/data";

export const metadata: Metadata = { title: "All Runes", description: "Every Rune of every Job." };

export default function RunesPage() {
  const runes = getRunes().sort(
    (a, b) => runeOrder(a.rarity) - runeOrder(b.rarity) || a.name.localeCompare(b.name),
  );
  const rows: BrowseRow[] = runes.map((r) => ({
    id: r.id,
    href: `/runes/${r.id}`,
    name: r.name,
    rarity: r.rarity,
    sprite: { kind: "rune", maxRank: r.maxRank ?? null },
    jobs: getRuneJobs(r),
    fits: r.fits,
    cells: [r.kind === "active" ? "Active" : "Passive", r.maxRank != null ? String(r.maxRank) : "—", r.fits.map((f) => f.charAt(0).toUpperCase() + f.slice(1)).join(", ")],
  }));
  const fits = [...new Set(runes.flatMap((r) => r.fits))].sort((a, b) => (a === "player" ? -1 : b === "player" ? 1 : a.localeCompare(b)));
  const jobs = getJobs().filter((j) => rows.some((r) => r.jobs.includes(j.id)));

  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">All Runes</h1>
      <p className="mt-3 max-w-2xl text-base text-muted-foreground">Every Rune of every Job.{" "}
        <Link href="/cursed-runes" className="text-link hover:underline">
          Cursed Runes
        </Link>{" "}
        have their own page.
      </p>
      <div className="mt-8">
        <BrowseTable
          rows={rows}
          config={{
            noun: ["Rune", "Runes"],
            first: "Rune",
            columns: ["Type", "Max Rank", "Fits"],
            jobs: jobs.map((j) => ({ id: j.id, name: j.name })),
            fits,
            rarityColumn: true,
          }}
        />
      </div>
    </>
  );
}

import type { Metadata } from "next";
import { BrowseTable, type BrowseRow } from "@/components/browse-table";
import { getGear, getJobs, RARITY_IDS } from "@/lib/data";

export const metadata: Metadata = { title: "Rune Tools", description: "Every Rune Tool of every Job." };

export default function ToolsPage() {
  const tools = getGear()
    .filter((g) => g.kind === "tool")
    .sort((a, b) => RARITY_IDS.indexOf(a.rarity) - RARITY_IDS.indexOf(b.rarity) || a.name.localeCompare(b.name));
  const rows: BrowseRow[] = tools.map((g) => ({
    id: g.id,
    href: `/gear/${g.id}`,
    name: g.name,
    rarity: g.rarity,
    sprite: { kind: "item" },
    jobs: [g.job],
    cells: [g.toolType ? g.toolType.charAt(0).toUpperCase() + g.toolType.slice(1) : "—", String(g.capacity), g.trait?.name ?? "—"],
  }));
  const jobs = getJobs().filter((j) => tools.some((g) => g.job === j.id));

  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">Rune Tools</h1>
      <p className="mt-3 max-w-2xl text-base text-muted-foreground">Pickaxes, axes and the other tools of every Job.</p>
      <div className="mt-8">
        <BrowseTable
          rows={rows}
          config={{
            noun: ["Rune Tool", "Rune Tools"],
            first: "Tool",
            columns: ["Type", "Capacity", "Trait"],
            jobs: jobs.map((j) => ({ id: j.id, name: j.name })),
            rarityColumn: true,
          }}
        />
      </div>
    </>
  );
}

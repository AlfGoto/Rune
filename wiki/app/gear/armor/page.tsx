import type { Metadata } from "next";
import { BrowseTable, type BrowseRow } from "@/components/browse-table";
import { getGear, getJobs, RARITY_IDS } from "@/lib/data";

export const metadata: Metadata = { title: "Rune Armor", description: "Every Rune Armor piece of every Job." };

export default function ArmorPage() {
  const armor = getGear()
    .filter((g) => g.kind === "armor")
    .sort((a, b) => RARITY_IDS.indexOf(a.rarity) - RARITY_IDS.indexOf(b.rarity) || a.name.localeCompare(b.name));
  const rows: BrowseRow[] = armor.map((g) => ({
    id: g.id,
    href: `/gear/${g.id}`,
    name: g.name,
    rarity: g.rarity,
    sprite: { kind: "item" },
    jobs: [g.job],
    cells: [g.slot ? g.slot.charAt(0).toUpperCase() + g.slot.slice(1) : "—", String(g.capacity), g.trait?.name ?? "—"],
  }));
  const jobs = getJobs().filter((j) => armor.some((g) => g.job === j.id));

  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">Rune Armor</h1>
      <p className="mt-3 max-w-2xl text-base text-muted-foreground">Every Rune Armor piece of every Job.</p>
      <div className="mt-8">
        <BrowseTable
          rows={rows}
          config={{
            noun: ["armor piece", "armor pieces"],
            first: "Armor",
            columns: ["Slot", "Capacity", "Trait"],
            jobs: jobs.map((j) => ({ id: j.id, name: j.name })),
            rarityColumn: true,
          }}
        />
      </div>
    </>
  );
}

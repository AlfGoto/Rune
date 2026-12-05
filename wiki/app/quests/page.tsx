import type { Metadata } from "next";
import { BrowseTable, type BrowseRow } from "@/components/browse-table";
import { getQuests } from "@/lib/data";

export const metadata: Metadata = { title: "Quests", description: "Every Quest Type, by Job." };

export default function QuestsPage() {
  const quests = getQuests();
  const rows: BrowseRow[] = quests.flatMap((q) =>
    q.questTypes.map((t) => ({
      id: `${q.job}:${t.id}`,
      name: t.name,
      jobs: [q.job],
      targets: Object.fromEntries(t.objective.map((o) => [o.tier, o.target])),
      cells: [],
    })),
  );

  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">Quests</h1>
      <p className="mt-3 max-w-2xl text-base text-muted-foreground">
        Every Quest Type, grouped by Job. The target grows with the Quest Tier.
      </p>
      <div className="mt-8">
        <BrowseTable
          rows={rows}
          config={{
            noun: ["Quest Type", "Quest Types"],
            first: "Quest Type",
            columns: [],
            jobs: quests.map((q) => ({ id: q.job, name: q.name })),
            rarityColumn: false,
            targetColumns: true,
          }}
        />
      </div>
    </>
  );
}

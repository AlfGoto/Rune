"use client";

import Link from "next/link";
import { Suspense } from "react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { RUNE_RARITY_IDS } from "@/lib/rarity-ids";
import { RarityGem } from "./rarity-gem";
import { RuneIcon } from "./rune-icon";
import { cn } from "@/lib/utils";

export type RuneRow = {
  id: string;
  name: string;
  rarity: string;
  active: boolean;
  maxRank: number | null;
  perRank: string;
  fits: string[];
};

const RARITIES = RUNE_RARITY_IDS;
const cap = (s: string) => s.charAt(0).toUpperCase() + s.slice(1);

/** The Runes tab: Rarity filter + table. The filter lives in the URL (`?rarity=epic`). */
export function JobRunes({ runes }: { runes: RuneRow[] }) {
  // useSearchParams needs a Suspense boundary in a static export; the fallback is the full table.
  return (
    <Suspense fallback={<Content runes={runes} rarity="all" onPick={() => {}} />}>
      <Filtered runes={runes} />
    </Suspense>
  );
}

function Filtered({ runes }: { runes: RuneRow[] }) {
  const router = useRouter();
  const pathname = usePathname();
  const param = useSearchParams().get("rarity") ?? "all";
  const rarity = RARITIES.includes(param) ? param : "all";
  return (
    <Content
      runes={runes}
      rarity={rarity}
      onPick={(r) => router.replace(r === "all" ? pathname : `${pathname}?rarity=${r}`, { scroll: false })}
    />
  );
}

function Content({ runes, rarity, onPick }: { runes: RuneRow[]; rarity: string; onPick: (r: string) => void }) {
  const shown = rarity === "all" ? runes : runes.filter((r) => r.rarity === rarity);
  return (
    <div>
      <div className="flex flex-wrap items-center gap-1" role="group" aria-label="Filter by Rarity">
        <FilterButton selected={rarity === "all"} onClick={() => onPick("all")}>
          All
        </FilterButton>
        {RARITIES.map((r) => (
          <FilterButton key={r} selected={rarity === r} onClick={() => onPick(r)}>
            <RarityGem id={r} />
            {cap(r)}
          </FilterButton>
        ))}
        <span className="ml-auto font-mono text-xs text-muted-foreground">
          {shown.length} {shown.length === 1 ? "Rune" : "Runes"}
        </span>
      </div>
      {shown.length === 0 ? (
        <p className="mt-6 text-sm text-muted-foreground">No Runes here yet.</p>
      ) : (
        <div className="mt-4 overflow-x-auto">
          <table className="w-full min-w-[640px] border-collapse text-left text-sm">
            <thead>
              <tr className="border-b text-xs text-muted-foreground">
                <th className="py-2 pr-4 font-normal">Rune</th>
                <th className="py-2 pr-4 font-normal">Rarity</th>
                <th className="py-2 pr-4 font-normal">Max Rank</th>
                <th className="py-2 pr-4 font-normal">Per Rank</th>
                <th className="py-2 font-normal">Fits</th>
              </tr>
            </thead>
            <tbody>
              {shown.map((r) => (
                <tr key={r.id} className="border-b">
                  <td className="py-2 pr-4">
                    <Link href={`/runes/${r.id}`} className="flex items-center gap-3 hover:underline">
                      <RuneIcon id={r.id} rarity={r.rarity} maxRank={r.maxRank} scale={2} />
                      <span>
                        <span className="font-medium">{r.name}</span>
                        {r.active && <span className="ml-2 text-xs text-muted-foreground">Active</span>}
                      </span>
                    </Link>
                  </td>
                  <td className="py-2 pr-4" style={{ color: `var(--r-${r.rarity})` }}>
                    {cap(r.rarity)}
                  </td>
                  <td className="py-2 pr-4 font-mono">{r.maxRank ?? "—"}</td>
                  <td className="py-2 pr-4 text-muted-foreground">{r.perRank}</td>
                  <td className="py-2 text-muted-foreground">{r.fits.map(cap).join(", ")}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function FilterButton({
  selected,
  onClick,
  children,
}: {
  selected: boolean;
  onClick: () => void;
  children: React.ReactNode;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={selected}
      className={cn(
        "inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 text-sm",
        selected ? "bg-muted font-medium text-foreground" : "text-muted-foreground hover:text-foreground",
      )}
    >
      {children}
    </button>
  );
}

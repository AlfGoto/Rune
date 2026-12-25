"use client";

import Link from "next/link";
import { Suspense } from "react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { RARITY_IDS, RUNE_RARITY_IDS } from "@/lib/rarity-ids";
import { RarityGem } from "./rarity-gem";
import { RuneIcon } from "./rune-icon";
import { cn } from "@/lib/utils";

export type BrowseRow = {
  id: string;
  /** Link target; absent for rows with no page (Quest Types). */
  href?: string;
  name: string;
  /** Absent for Quest Types (they have one target per Rarity instead). */
  rarity?: string;
  /** Rune sprite (composed) or item sprite (tool / armor PNG). Absent = no sprite. */
  sprite?: { kind: "rune"; maxRank: number | null } | { kind: "item" };
  /** Job ids this row belongs to (can be empty). */
  jobs: string[];
  /** Places a Rune fits (only for /runes). */
  fits?: string[];
  /** Quest target per Rarity (only for /quests). */
  targets?: Record<string, number>;
  /** Plain cells, in the order of `columns`. */
  cells: string[];
};

export type BrowseConfig = {
  /** Singular and plural word for the count ("Rune", "Runes"). */
  noun: [string, string];
  /** Header of the first column. */
  first: string;
  /** Headers of the plain cells. */
  columns: string[];
  /** The Jobs offered in the Job filter (id + name). */
  jobs: { id: string; name: string }[];
  /** The Fits offered in the Fits filter. Absent = no Fits filter. */
  fits?: string[];
  /** Show the Rarity column. False for Quest Types (target columns instead). */
  rarityColumn: boolean;
  /** Show a target per Rarity (Quest Types). */
  targetColumns?: boolean;
};

const cap = (s: string) => s.charAt(0).toUpperCase() + s.slice(1);

/** A Browse table: Rarity, Job and (Runes) Fits filters, all kept in the URL. */
export function BrowseTable(props: { rows: BrowseRow[]; config: BrowseConfig }) {
  // useSearchParams needs a Suspense boundary in a static export; the fallback is the full table.
  return (
    <Suspense fallback={<Content {...props} params={new URLSearchParams()} onChange={() => {}} />}>
      <Filtered {...props} />
    </Suspense>
  );
}

function Filtered(props: { rows: BrowseRow[]; config: BrowseConfig }) {
  const router = useRouter();
  const pathname = usePathname();
  const params = useSearchParams();
  return (
    <Content
      {...props}
      params={params}
      onChange={(key, value) => {
        const next = new URLSearchParams(params.toString());
        if (value === "all") next.delete(key);
        else next.set(key, value);
        const qs = next.toString();
        router.replace(qs ? `${pathname}?${qs}` : pathname, { scroll: false });
      }}
    />
  );
}

function Content({
  rows,
  config,
  params,
  onChange,
}: {
  rows: BrowseRow[];
  config: BrowseConfig;
  params: { get(name: string): string | null };
  onChange: (key: string, value: string) => void;
}) {
  const pick = (key: string, allowed: string[]) => {
    const v = params.get(key) ?? "all";
    return allowed.includes(v) ? v : "all";
  };
  // Cursed is only offered when the rows hold a Cursed Rune.
  const filterRarities = rows.some((r) => r.rarity === "cursed") ? RUNE_RARITY_IDS : RARITY_IDS;
  const rarity = pick("rarity", filterRarities);
  const job = pick("job", config.jobs.map((j) => j.id));
  const fit = pick("fits", config.fits ?? []);

  const shown = rows.filter(
    (r) =>
      (rarity === "all" || !r.rarity || r.rarity === rarity) &&
      (job === "all" || r.jobs.includes(job)) &&
      (fit === "all" || (r.fits ?? []).includes(fit)),
  );
  const tiers = rarity === "all" ? RARITY_IDS : [rarity];
  const jobName = (id: string) => config.jobs.find((j) => j.id === id)?.name ?? cap(id);

  return (
    <div>
      <div className="flex flex-wrap items-center gap-1" role="group" aria-label="Filter by Rarity">
        <FilterButton selected={rarity === "all"} onClick={() => onChange("rarity", "all")}>
          All
        </FilterButton>
        {filterRarities.map((r) => (
          <FilterButton key={r} selected={rarity === r} onClick={() => onChange("rarity", r)}>
            <RarityGem id={r} />
            {cap(r)}
          </FilterButton>
        ))}
        <span className="ml-auto font-mono text-xs text-muted-foreground">
          {shown.length} {shown.length === 1 ? config.noun[0] : config.noun[1]}
        </span>
      </div>

      <FilterRow label="Job" value={job} onPick={(v) => onChange("job", v)} options={config.jobs.map((j) => [j.id, j.name])} />
      {config.fits && (
        <FilterRow
          label="Fits"
          value={fit}
          onPick={(v) => onChange("fits", v)}
          options={config.fits.map((f) => [f, cap(f)])}
        />
      )}

      {shown.length === 0 ? (
        <p className="mt-6 text-sm text-muted-foreground">Nothing here yet.</p>
      ) : (
        <div className="mt-4 overflow-x-auto">
          <table className="w-full min-w-[640px] border-collapse text-left text-sm">
            <thead>
              <tr className="border-b text-xs text-muted-foreground">
                <th className="py-2 pr-4 font-normal">{config.first}</th>
                {config.rarityColumn && <th className="py-2 pr-4 font-normal">Rarity</th>}
                <th className="py-2 pr-4 font-normal">Job</th>
                {config.columns.map((c) => (
                  <th key={c} className="py-2 pr-4 font-normal">
                    {c}
                  </th>
                ))}
                {config.targetColumns && (
                  <th className="py-2 font-normal">{tiers.length === 1 ? `${cap(tiers[0])} target` : "Targets by Tier"}</th>
                )}
              </tr>
            </thead>
            <tbody>
              {shown.map((r) => (
                <tr key={r.id} className="border-b">
                  <td className="py-2 pr-4">
                    {r.href ? (
                      <Link href={r.href} className="flex items-center gap-3 hover:underline">
                        <Name row={r} />
                      </Link>
                    ) : (
                      <span className="flex items-center gap-3">
                        <Name row={r} />
                      </span>
                    )}
                  </td>
                  {config.rarityColumn && (
                    <td className="py-2 pr-4" style={r.rarity ? { color: `var(--r-${r.rarity})` } : undefined}>
                      {r.rarity ? cap(r.rarity) : "—"}
                    </td>
                  )}
                  <td className="py-2 pr-4 text-muted-foreground">
                    {r.jobs.length > 0 ? r.jobs.map(jobName).join(", ") : "Any"}
                  </td>
                  {r.cells.map((c, i) => (
                    <td key={i} className="py-2 pr-4 text-muted-foreground">
                      {c}
                    </td>
                  ))}
                  {config.targetColumns && (
                    <td className="py-2 font-mono">
                      {tiers.map((t, i) => (
                        <span key={t}>
                          {i > 0 && <span className="text-muted-foreground"> / </span>}
                          <span title={cap(t)} style={{ color: `var(--r-${t})` }}>{r.targets?.[t] ?? "—"}</span>
                        </span>
                      ))}
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function Name({ row }: { row: BrowseRow }) {
  return (
    <>
      {row.sprite?.kind === "rune" && row.rarity && (
        <RuneIcon id={row.id} rarity={row.rarity} maxRank={row.sprite.maxRank} scale={2} />
      )}
      {row.sprite?.kind === "item" && (
        <span
          aria-hidden
          className="inline-block size-8 shrink-0"
          style={{
            backgroundImage: `url(/sprites/item/${row.id}.png)`,
            backgroundSize: "32px auto",
            backgroundPosition: "0 0",
            backgroundRepeat: "no-repeat",
            imageRendering: "pixelated",
          }}
        />
      )}
      <span className="font-medium">{row.name}</span>
    </>
  );
}

function FilterRow({
  label,
  value,
  onPick,
  options,
}: {
  label: string;
  value: string;
  onPick: (v: string) => void;
  options: [string, string][];
}) {
  return (
    <div className="mt-2 flex flex-wrap items-center gap-1" role="group" aria-label={`Filter by ${label}`}>
      <span className="w-10 text-xs text-muted-foreground">{label}</span>
      <FilterButton selected={value === "all"} onClick={() => onPick("all")}>
        All
      </FilterButton>
      {options.map(([id, name]) => (
        <FilterButton key={id} selected={value === id} onClick={() => onPick(id)}>
          {name}
        </FilterButton>
      ))}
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

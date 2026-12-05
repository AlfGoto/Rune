"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { ItemSprite, RARITY_TEXT } from "@/components/gear-parts";
import { JobIcon } from "@/components/job-icon";
import { RuneIcon } from "@/components/rune-icon";
import { cn } from "@/lib/utils";
import type { SearchEntry, SearchGroup } from "@/lib/search";

export const OPEN_SEARCH_EVENT = "rune:open-search";

const GROUPS: SearchGroup[] = ["Runes", "Tools", "Armor", "Components", "Jobs", "Guides"];
const PER_GROUP = 6;

/** Lower is better. Every word must match somewhere. Name matches beat text matches. */
function score(e: SearchEntry, words: string[]): number {
  const name = e.name.toLowerCase();
  let total = 0;
  for (const w of words) {
    if (name.startsWith(w)) total += 0;
    else if (name.includes(` ${w}`) || name.includes(`: ${w}`)) total += 1;
    else if (name.includes(w)) total += 2;
    else if (e.text.includes(w)) total += 5;
    else return Infinity;
  }
  return total;
}

function search(index: SearchEntry[], query: string): SearchEntry[] {
  const words = query.toLowerCase().split(/\s+/).filter(Boolean);
  const byGroup = new Map<SearchGroup, SearchEntry[]>();
  if (words.length === 0) {
    // No query: suggest Jobs and guides.
    for (const e of index) {
      if (e.group !== "Jobs" && e.group !== "Guides") continue;
      const list = byGroup.get(e.group) ?? [];
      if (list.length < PER_GROUP) byGroup.set(e.group, [...list, e]);
    }
  } else {
    const scored = index
      .map((e) => ({ e, s: score(e, words) }))
      .filter((x) => x.s !== Infinity)
      .sort((a, b) => a.s - b.s || a.e.name.localeCompare(b.e.name));
    for (const { e } of scored) {
      const list = byGroup.get(e.group) ?? [];
      if (list.length < PER_GROUP) byGroup.set(e.group, [...list, e]);
    }
  }
  return GROUPS.flatMap((g) => byGroup.get(g) ?? []);
}

function Sprite({ e }: { e: SearchEntry }) {
  if (e.group === "Runes") return <RuneIcon id={e.id} rarity={e.rarity ?? "common"} maxRank={e.maxRank} logo={e.logo} />;
  if (e.group === "Jobs") return <JobIcon id={e.id} planned={e.planned} className="m-2" />;
  if (e.group === "Guides") return <span aria-hidden className="m-2 inline-block size-4" />;
  return <ItemSprite id={e.id} />;
}

export function SearchDialog() {
  const router = useRouter();
  const ref = useRef<HTMLDialogElement>(null);
  const listRef = useRef<HTMLDivElement>(null);
  const loading = useRef(false);
  const [index, setIndex] = useState<SearchEntry[] | null>(null);
  const [query, setQuery] = useState("");
  const [active, setActive] = useState(0);

  const open = useCallback(() => {
    const d = ref.current;
    if (d && !d.open) d.showModal();
    // The index is loaded the first time the search opens.
    if (!loading.current) {
      loading.current = true;
      fetch("/search-index.json")
        .then((r) => r.json())
        .then((data: SearchEntry[]) => setIndex(data))
        .catch(() => {
          loading.current = false;
          setIndex([]);
        });
    }
  }, []);

  useEffect(() => {
    const onKey = (ev: KeyboardEvent) => {
      if ((ev.metaKey || ev.ctrlKey) && ev.key.toLowerCase() === "k") {
        ev.preventDefault();
        if (ref.current?.open) ref.current.close();
        else open();
      }
    };
    window.addEventListener("keydown", onKey);
    window.addEventListener(OPEN_SEARCH_EVENT, open);
    return () => {
      window.removeEventListener("keydown", onKey);
      window.removeEventListener(OPEN_SEARCH_EVENT, open);
    };
  }, [open]);

  const results = useMemo(() => (index ? search(index, query) : []), [index, query]);

  useEffect(() => {
    listRef.current?.querySelector('[data-active="true"]')?.scrollIntoView({ block: "nearest" });
  }, [active, results]);

  const go = (e: SearchEntry) => {
    ref.current?.close();
    router.push(e.href);
  };

  const onKeyDown = (ev: React.KeyboardEvent) => {
    if (ev.key === "ArrowDown") {
      ev.preventDefault();
      setActive((a) => Math.max(Math.min(a + 1, results.length - 1), 0));
    } else if (ev.key === "ArrowUp") {
      ev.preventDefault();
      setActive((a) => Math.max(a - 1, 0));
    } else if (ev.key === "Enter" && results[active]) {
      ev.preventDefault();
      go(results[active]);
    }
  };

  let lastGroup: SearchGroup | null = null;
  return (
    <dialog
      ref={ref}
      aria-label="Search the wiki"
      onClose={() => {
        setQuery("");
        setActive(0);
      }}
      onClick={(ev) => {
        if (ev.target === ref.current) ref.current?.close(); // click on the backdrop
      }}
      className="m-auto mt-[12vh] w-[min(640px,calc(100vw-2rem))] overflow-hidden rounded-xl border bg-background p-0 text-foreground shadow-2xl backdrop:bg-black/50"
    >
      <div onKeyDown={onKeyDown}>
        <input
          autoFocus
          value={query}
          onChange={(ev) => {
            setQuery(ev.target.value);
            setActive(0);
          }}
          placeholder="Search Runes, gear, Jobs and guides…"
          aria-label="Search"
          className="h-14 w-full border-b bg-transparent px-5 text-base outline-none placeholder:text-muted-foreground"
        />
        <div ref={listRef} role="listbox" className="max-h-[min(420px,60vh)] overflow-y-auto p-2">
          {index === null && <p className="px-3 py-6 text-center text-sm text-muted-foreground">Loading…</p>}
          {index !== null && results.length === 0 && (
            <p className="px-3 py-6 text-center text-sm text-muted-foreground">No results.</p>
          )}
          {results.map((e, i) => {
            const heading = e.group !== lastGroup ? e.group : null;
            lastGroup = e.group;
            return (
              <div key={`${e.group}:${e.id}`}>
                {heading && (
                  <div className="px-3 pb-1 pt-3 text-xs font-medium uppercase tracking-wide text-muted-foreground">
                    {heading}
                  </div>
                )}
                <button
                  type="button"
                  role="option"
                  aria-selected={i === active}
                  data-active={i === active}
                  onMouseMove={() => setActive(i)}
                  onClick={() => go(e)}
                  className={cn(
                    "flex w-full items-center gap-3 rounded-md px-3 py-1.5 text-left text-sm",
                    i === active && "bg-muted",
                  )}
                >
                  <Sprite e={e} />
                  <span className="min-w-0 flex-1">
                    <span className={cn("block truncate font-medium", e.rarity && RARITY_TEXT[e.rarity])}>{e.name}</span>
                    {e.hint && <span className="block truncate text-xs text-muted-foreground">{e.hint}</span>}
                  </span>
                </button>
              </div>
            );
          })}
        </div>
        <div className="flex items-center justify-between border-t px-5 py-2 text-xs text-muted-foreground">
          <span>↑ ↓ to move · Enter to open</span>
          <span>Esc to close</span>
        </div>
      </div>
    </dialog>
  );
}

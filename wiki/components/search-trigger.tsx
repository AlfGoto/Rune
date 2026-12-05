"use client";

import { OPEN_SEARCH_EVENT } from "@/components/search-dialog";

/** A field that looks like a search box and opens the ⌘K dialog. */
export function SearchTrigger() {
  return (
    <button
      type="button"
      onClick={() => window.dispatchEvent(new Event(OPEN_SEARCH_EVENT))}
      className="mt-8 flex h-12 w-full max-w-xl items-center justify-between rounded-lg border bg-background px-4 text-left text-base text-muted-foreground hover:bg-muted"
    >
      <span>Search Runes, gear, Jobs and guides…</span>
      <kbd className="rounded border px-1.5 py-0.5 font-mono text-xs">⌘K</kbd>
    </button>
  );
}

import { dataFiles } from "./data.generated";

// The only place that reads wiki/data/**. The files are bundled at build time through
// lib/data.generated.ts (see scripts/generate-data-index.mjs): no fs at runtime.

export type Job = {
  id: string;
  name: string;
  description?: string;
  status: "playable" | "planned";
};

/** Every JSON file of one data/ folder (e.g. "jobs"), not recursive. */
function readDir<T>(dir: string): T[] {
  const prefix = `${dir}/`;
  return Object.entries(dataFiles)
    .filter(([file]) => file.startsWith(prefix) && !file.slice(prefix.length).includes("/"))
    .map(([, data]) => data as T);
}

/** All Jobs, sorted by name. */
export function getJobs(): Job[] {
  return readDir<Job>("jobs").sort((a, b) => a.name.localeCompare(b.name));
}

export type RuneRank = {
  rank: number;
  value: number;
  capacityCost: number;
  description?: string;
  cooldownSeconds?: number;
};

export type RuneVariant = {
  id: string;
  name: string;
  fits: string[];
  subject: string;
  subjectType: "ore" | "wood" | "place" | "biome";
};

export type Rune = {
  id: string;
  name: string;
  rarity: string;
  kind: "passive" | "active";
  /** Absent = no Max Rank. */
  maxRank?: number;
  jobs: string[];
  fits: string[];
  ranks: RuneRank[];
  sources: { cacheRarity?: string; [k: string]: unknown };
  variants?: RuneVariant[];
};

/** All Runes, sorted by name. */
export function getRunes(): Rune[] {
  return readDir<Rune>("runes").sort((a, b) => a.name.localeCompare(b.name));
}

export function getRune(id: string): Rune | undefined {
  return getRunes().find((r) => r.id === id);
}

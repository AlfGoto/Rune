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

export type JobDetail = Job & {
  accountRate?: number;
  blockXp?: Record<string, number>;
};

export type Rune = {
  id: string;
  name: string;
  rarity: string;
  kind: "passive" | "active";
  maxRank?: number | null;
  fits: string[];
  ranks: { rank: number; value?: number; description?: string; capacityCost?: number }[];
};

export const RARITY_IDS = ["common", "uncommon", "rare", "epic", "legendary"];

/** The tool whose Runes a Job page lists. A Job with no entry here lists none. */
export const JOB_TOOL: Record<string, { fit: string; plural: string }> = {
  mining: { fit: "pickaxe", plural: "pickaxes" },
  woodcutting: { fit: "axe", plural: "axes" },
  farming: { fit: "hoe", plural: "hoes" },
  excavation: { fit: "shovel", plural: "shovels" },
};

export function getJob(id: string): JobDetail | undefined {
  return dataFiles[`jobs/${id}.json`] as JobDetail | undefined;
}

/** Runes that fit the Job's tool, sorted by Rarity then name. */
export function getJobRunes(jobId: string): Rune[] {
  const fit = JOB_TOOL[jobId]?.fit;
  if (!fit) return [];
  return readDir<Rune>("runes")
    .filter((r) => r.fits.includes(fit))
    .sort(
      (a, b) =>
        RARITY_IDS.indexOf(a.rarity) - RARITY_IDS.indexOf(b.rarity) || a.name.localeCompare(b.name),
    );
}

/** How many tools and armor pieces belong to the Job. */
export function getJobGearCounts(jobId: string): { tools: number; armor: number } {
  const count = (dir: string) => readDir<{ job?: string }>(dir).filter((g) => g.job === jobId).length;
  return { tools: count("tools"), armor: count("armor") };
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

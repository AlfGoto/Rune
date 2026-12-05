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

export function getJob(id: string): Job | undefined {
  return getJobs().find((j) => j.id === id);
}

// ---- Gear: Rune Tools, Rune Armor pieces, Components ----

export type Ref = { id: string; name: string };

export type Ingredient = { count: number; id: string; name?: string; type: "item" | "vanilla" };

export type Recipe = { amount: number; ingredients: Ingredient[]; shape: string[] };

export type Source = {
  chancePercent: number;
  job: string;
  minJobLevel: number;
  table: string;
  via: "chest" | "quest";
};

export type Unlock =
  | { type: "job_level"; job: string; level: number }
  | { type: "blueprint"; blueprint: string; milestones: { job: string; level: number }[]; sources: Source[] }
  | { type: "found"; sources: Source[] };

export type Gear = {
  id: string;
  kind: "tool" | "armor";
  name: string;
  job: string;
  rarity: string;
  category: "standard" | "craftable_legendary" | "relic" | "fused_relic";
  capacity: number;
  runeSlots: number;
  durability: number;
  trait: { id: string; name: string; description: string };
  recipe?: Recipe;
  unlock: Unlock;
  upgradesFrom: Ref[];
  upgradesInto: Ref[];
  // tools
  toolType?: string;
  harvestTier?: string;
  speed?: number;
  mastery?: { actionsPerCapacity: number; counts: string; enabled: boolean; maxBonus: number };
  // armor
  slot?: string;
  protection?: number;
  toughness?: number;
};

export type Component = {
  id: string;
  name: string;
  job: string;
  rarity: string;
  recipe?: Recipe;
  unlock: Unlock;
  usedBy: Ref[];
};

/** Every Rune Tool and Rune Armor piece, sorted by name. */
export function getGear(): Gear[] {
  return [...readDir<Gear>("tools"), ...readDir<Gear>("armor")].sort((a, b) => a.name.localeCompare(b.name));
}

export function getGearById(id: string): Gear | undefined {
  return getGear().find((g) => g.id === id);
}

/** Every Component, sorted by name. */
export function getComponents(): Component[] {
  return readDir<Component>("components").sort((a, b) => a.name.localeCompare(b.name));
}

export function getComponentById(id: string): Component | undefined {
  return getComponents().find((c) => c.id === id);
}

/** Where a gear id or Component id has its page, or undefined for a vanilla item. */
export function pageOf(id: string): string | undefined {
  if (getGearById(id)) return `/gear/${id}`;
  if (getComponentById(id)) return `/components/${id}`;
  return undefined;
}

export type Rarity = { id: string; name: string; toolCapacity: number; harvestTier: string };

export function getRarity(id: string): Rarity | undefined {
  const file = dataFiles["rarities.json"] as unknown as { rarities: Rarity[] };
  return file.rarities.find((r) => r.id === id);
}

import { dataFiles } from "./data.generated";
import { RARITY_IDS } from "./rarity-ids";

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

/** XP numbers of the Jobs that do not give XP per block: exported from the config (see JobsExporter). */
export type XpRules = {
  /** Combat, Archery. */
  dangerBonusPercent?: number;
  spawnerPercent?: number;
  slimeMinSize?: number;
  repeat?: { radius: number; windowSeconds: number; freeKills: number; stepPercent: number; minPercent: number };
  mobXp?: Record<string, number>;
  /** Fishing: XP per catch, by Rarity (and `junk`). */
  catchXp?: Record<string, number>;
  /** Agility. */
  xpPerBlock?: number;
  areaRadius?: number;
  fullXpSeconds?: number;
  noXpSeconds?: number;
};

export type JobDetail = Job & {
  accountRate?: number;
  blockXp?: Record<string, number>;
  xpRules?: XpRules;
};

export { RARITY_IDS };

/** Sort order of a Rune: the five Rarities, then Cursed. */
export const runeOrder = (rarity: string) => (rarity === "cursed" ? RARITY_IDS.length : RARITY_IDS.indexOf(rarity));

/**
 * The tools of a Job: the Rune Fits that make a Rune belong to the Job, and its tool tab.
 * A Job with no entry has no tool tab and only lists the Runes that name it in `jobs` (Agility).
 */
export const JOB_TOOL: Record<string, { fits: string[]; plural: string; label: string }> = {
  mining: { fits: ["pickaxe"], plural: "pickaxes", label: "Pickaxes" },
  woodcutting: { fits: ["axe"], plural: "axes", label: "Axes" },
  farming: { fits: ["hoe"], plural: "hoes", label: "Hoes" },
  excavation: { fits: ["shovel"], plural: "shovels", label: "Shovels" },
  combat: { fits: ["sword_like"], plural: "weapons", label: "Weapons" },
  archery: { fits: ["bow_like", "wand"], plural: "weapons", label: "Weapons" },
  fishing: { fits: ["fishing_rod"], plural: "rods", label: "Rods" },
};

export function getJob(id: string): JobDetail | undefined {
  return dataFiles[`jobs/${id}.json`] as JobDetail | undefined;
}

/** The Runes of a Job (the same rule as `getRuneJobs`), sorted by Rarity then name. */
export function getJobRunes(jobId: string): Rune[] {
  return readDir<Rune>("runes")
    .filter((r) => getRuneJobs(r).includes(jobId))
    .sort(
      (a, b) =>
        runeOrder(a.rarity) - runeOrder(b.rarity) || a.name.localeCompare(b.name),
    );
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
  /** Cursed Runes: the two halves of the description. */
  power?: string;
  price?: string;
  cooldownSeconds?: number;
};

export type RuneVariant = {
  id: string;
  name: string;
  fits: string[];
  subject: string;
  subjectType: "ore" | "wood" | "block" | "place" | "biome";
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

/** The Jobs a Rune belongs to: its own `jobs`, plus the Jobs whose tool it fits. */
export function getRuneJobs(r: Rune): string[] {
  const jobs = new Set(r.jobs);
  for (const [job, { fits }] of Object.entries(JOB_TOOL)) if (fits.some((f) => r.fits.includes(f))) jobs.add(job);
  return [...jobs].sort();
}

/** Quest Types of every Job that has a quests file, sorted by Job name. */
export function getQuests(): JobQuests[] {
  return readDir<JobQuests>("quests").sort((a, b) => a.name.localeCompare(b.name));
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
  via: "chest" | "quest" | "fishing";
};

export type Unlock =
  | { type: "job_level"; job: string; level: number }
  | { type: "blueprint"; blueprint: string; sources: Source[] }
  | { type: "found"; sources: Source[]; note?: string };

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
  /** Absent for gear with no Trait (e.g. Flint Knife). */
  trait?: { id: string; name: string; description: string };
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

/** The Job's Rune Tools / Rune Armor pieces, sorted by Rarity then name. */
function jobGear(jobId: string, kind: "tool" | "armor"): Gear[] {
  return getGear()
    .filter((g) => g.job === jobId && g.kind === kind)
    .sort((a, b) => RARITY_IDS.indexOf(a.rarity) - RARITY_IDS.indexOf(b.rarity) || a.name.localeCompare(b.name));
}

export const getJobTools = (jobId: string) => jobGear(jobId, "tool");
export const getJobArmor = (jobId: string) => jobGear(jobId, "armor");

export type JobTabInfo = { id: string; label: string; href: string };

/**
 * Every tab of a Job page, in order. The ONE source: the Job shell links to these
 * and `/jobs/<id>/[tab]` builds its static pages from the same list, so a link cannot 404.
 */
export function jobTabs(jobId: string): JobTabInfo[] {
  const job = getJob(jobId);
  if (!job) return [];
  const tabs: JobTabInfo[] = [{ id: "runes", label: "Runes", href: `/jobs/${jobId}` }];
  const tool = JOB_TOOL[jobId];
  if (tool && getJobTools(jobId).length > 0) {
    tabs.push({ id: tool.plural, label: tool.label, href: `/jobs/${jobId}/${tool.plural}` });
  }
  if (getJobArmor(jobId).length > 0) tabs.push({ id: "armor", label: "Armor", href: `/jobs/${jobId}/armor` });
  if (getJobQuests(jobId)) tabs.push({ id: "quests", label: "Quests", href: `/jobs/${jobId}/quests` });
  if (job.blockXp) {
    // A Job with no block table (Combat, Archery, Fishing, Agility) has a plain XP tab.
    const label = Object.keys(job.blockXp).length > 0 ? "XP per block" : "XP";
    tabs.push({ id: "xp", label, href: `/jobs/${jobId}/xp` });
  }
  return tabs;
}

/** The tabs served by `/jobs/<id>/[tab]`: tool and armor. Runes, Quests and XP have their own routes. */
export function jobGearTabs(jobId: string): string[] {
  return jobTabs(jobId)
    .map((t) => t.id)
    .filter((id) => id !== "runes" && id !== "quests" && id !== "xp");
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
  return file.rarities.find((r) => r.id === id) ?? (id === "cursed" ? (getCursed() as unknown as Rarity) : undefined);
}

/** The Cursed tier: not one of the five Rarities (no tools, no Quests). */
export type Cursed = { id: string; name: string; colour: string; runeCost: number };

export function getCursed(): Cursed {
  return (dataFiles["rarities.json"] as unknown as { cursed: Cursed }).cursed;
}

// ---- Guide pages: Rarities, Capacity & Ranks, Rune Caches ----

export type RarityFull = Rarity & { colour: string; armorPoints: number; order: number; questTierMinJobLevel: number };

/** The five Rarities, lowest first. */
export function getRarities(): RarityFull[] {
  const file = dataFiles["rarities.json"] as unknown as { rarities: RarityFull[] };
  return [...file.rarities].sort((a, b) => a.order - b.order);
}

export type CapacityData = {
  account: { curveBase: number; curveExponent: number };
  axeMasteryActions: number;
  pickaxeMasteryActions: number;
  player: { base: number; max: number; perAccountLevel: number };
  rarities: { id: string; masteryMaxBonus: number; runeCostRank1: number; toolCapacity: number }[];
  runeCostPerRank: number;
  weaponMasteryKills: number;
};

export function getCapacity(): CapacityData {
  return dataFiles["capacity.json"] as unknown as CapacityData;
}

export type CachesData = {
  dropRule: {
    dropRarity: string;
    jobBias: number;
    percentPerJobXp: number;
    perJob: Record<string, { maxChancePercent: number; minChancePercent: number }>;
  };
  entries: { baseWeight: number; entryRarity: string; kind: string; runeRarity?: string; amount?: number }[];
  milestoneRule: { epicEvery: number; legendaryEvery: number; table: Record<string, string> };
  rarities: { id: string; name: string; boost: number; rolls: number; odds: { chancePercent: number; entry: number }[] }[];
  table: string;
};

export type CursedData = {
  lock: { ticks: number; minutes: number; days: number };
  chests: { table: string; chancePercent: number; structure?: string }[];
  altar: {
    nightChancePercent: number;
    minDanger: number;
    healthCostPercent: number;
    healthBonusPercent: number;
    damageBonusPercent: number;
    leaveDistance: number;
    waveCount: number;
    waveSizes: number[];
  };
};

export function getCursedData(): CursedData {
  return dataFiles["cursed.json"] as unknown as CursedData;
}

export function getCaches(): CachesData {
  return dataFiles["caches.json"] as unknown as CachesData;
}

// ---- Job page: Quests, XP per block, Level unlocks ----

export type JobUnlock = { id: string; kind: "recipe" | "milestone_cache"; name: string };

export type JobLevel = { level: number; totalXp: number; xpToNext: number };

export type JobFull = JobDetail & {
  levels?: JobLevel[];
  unlocks?: { level: number; unlocks: JobUnlock[] }[];
};

export type QuestTier = { tier: string; name: string; minJobLevel: number; multiplier: number };

export type QuestType = {
  id: string;
  name: string;
  baseSize: number;
  objective: { tier: string; target: number }[];
};

export type JobQuests = {
  job: string;
  name: string;
  questMinJobLevel: number;
  questTypes: QuestType[];
  rerollTokens: { earnedPerWorldDay: number; maxTokens: number };
  tiers: QuestTier[];
};

/** The Job's Quest data, or undefined when it has no Quests yet. */
export function getJobQuests(jobId: string): JobQuests | undefined {
  return dataFiles[`quests/${jobId}.json`] as unknown as JobQuests | undefined;
}

/** "iron_ore" becomes "Iron ore". */
export function blockName(key: string): string {
  const s = key.replace(/_/g, " ");
  return s.charAt(0).toUpperCase() + s.slice(1);
}

/** Level to what it unlocks, one text each. Quest Tiers that need a level are added. */
export function getJobUnlockRows(jobId: string): { level: number; items: { text: string; href?: string }[] }[] {
  const job = getJob(jobId) as JobFull | undefined;
  const byLevel = new Map<number, { text: string; href?: string }[]>();
  const add = (level: number, text: string, href?: string) =>
    byLevel.set(level, [...(byLevel.get(level) ?? []), { text, href }]);
  for (const row of job?.unlocks ?? []) {
    for (const u of row.unlocks) {
      if (u.id.startsWith("test_")) continue; // test content never shows publicly
      add(row.level, u.name, pageOf(u.id));
    }
  }
  for (const t of getJobQuests(jobId)?.tiers ?? []) {
    if (t.minJobLevel > 1) add(t.minJobLevel, `${t.name} Quests`);
  }
  return [...byLevel.entries()].sort((a, b) => a[0] - b[0]).map(([level, items]) => ({ level, items }));
}


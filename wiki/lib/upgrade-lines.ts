import { RARITY_IDS, type Gear } from "./data";

export type UpgradeLine = {
  /** Where the label comes from: see LINE_LABELS. */
  label: string;
  /** Each step is one piece, or several pieces combined (shown with `+`). */
  steps: Gear[][];
};

/**
 * Display labels, in display order. Key = the id of the line's first piece (or of its result for a
 * fusion line). The lines themselves are built from the exported recipes (`upgradesFrom`).
 */
const LINE_LABELS: [string, string][] = [
  ["flint_pickaxe", "Unbreaking"],
  ["coal_pickaxe", "Speed"],
  ["bone_pickaxe", "Detection"],
  ["magnetite_pickaxe", "Loot"],
  ["worldheart", "Relics"],
  ["flint_hatchet", "Unbreaking"],
  ["stone_hatchet", "Speed"],
  ["orchard_axe", "Harvest"],
  ["worldfeller", "Relics"],
  ["grovewarden", "Relics"],
  // Combat weapons: swords (two lines), daggers, then the fused Relic.
  ["flint_sword", "Sword"],
  ["bone_sword", "Bone"],
  ["flint_knife", "Dagger"],
  ["oblivion", "Relics"],
  // Archery weapons: bows, crossbows, wands, then the fused Relic.
  ["hunters_bow", "Bow"],
  ["iron_crossbow", "Crossbow"],
  ["apprentice_wand", "Wand"],
  ["sunfire", "Relics"],
  // Fishing rods: the four lines of docs/jobs/fishing.md, then the two Legendary fusions.
  ["reed_rod", "Swift"],
  ["clover_rod", "Lucky"],
  ["twin_rod", "Bountiful"],
  ["basalt_rod", "Magma"],
  ["tidecaller", "Tidecaller (Swift + Lucky + Bountiful)"],
  ["worldfisher", "Worldfisher (all four lines)"],
];

const byRarityThenName = (a: Gear, b: Gear) =>
  RARITY_IDS.indexOf(a.rarity) - RARITY_IDS.indexOf(b.rarity) || a.name.localeCompare(b.name);

/**
 * Builds the Upgrade lines of a set of tools from their recipes.
 * - A chain starts at a piece with no parent and follows single-parent upgrades.
 * - A fusion (a piece with 2+ parents) is a line of its own: its parents (combined) then the result.
 * - A piece that only feeds a fusion is shown in the fusion line, not alone.
 * - Pieces in no line are returned as `standalone`.
 */
export function buildUpgradeLines(tools: Gear[]): { lines: UpgradeLine[]; standalone: Gear[] } {
  const byId = new Map(tools.map((t) => [t.id, t]));
  const parents = (t: Gear) => t.upgradesFrom.map((r) => byId.get(r.id)).filter((g): g is Gear => !!g);
  const children = (t: Gear) => tools.filter((c) => parents(c).some((p) => p.id === t.id));

  // A piece that feeds a fusion is shown in that fusion line, so chains stop before it.
  const fusionParents = new Set(
    tools.filter((t) => parents(t).length >= 2).flatMap((t) => parents(t).map((p) => p.id)),
  );

  const follow = (start: Gear): Gear[][] => {
    const steps = [[start]];
    let cur = start;
    for (;;) {
      const next = children(cur)
        .filter((c) => parents(c).length === 1 && !fusionParents.has(c.id))
        .sort(byRarityThenName)[0];
      if (!next) return steps;
      steps.push([next]);
      cur = next;
    }
  };

  const inLine = new Set<string>();
  const built: { key: string; steps: Gear[][]; fusion: boolean }[] = [];

  for (const t of tools) {
    if (parents(t).length !== 0) continue;
    const steps = follow(t);
    // A lone piece is shown in a fusion line or listed as standalone, unless a chain piece follows it.
    if (steps.length === 1 && (fusionParents.has(t.id) || children(t).length === 0)) continue;
    built.push({ key: t.id, steps, fusion: false });
    steps.flat().forEach((g) => inLine.add(g.id));
  }
  // A fusion shows its full recipe. Its parents are not in a chain, so each piece appears once.
  for (const t of tools) {
    if (parents(t).length < 2) continue;
    const steps = [parents(t).sort(byRarityThenName), [t], ...follow(t).slice(1)];
    built.push({ key: t.id, steps, fusion: true });
    steps.flat().forEach((g) => inLine.add(g.id));
  }

  const order = (key: string) => {
    const i = LINE_LABELS.findIndex(([k]) => k === key);
    return i < 0 ? LINE_LABELS.length : i;
  };
  built.sort((a, b) => order(a.key) - order(b.key) || a.key.localeCompare(b.key));

  const lines = built.map((b) => ({
    label: LINE_LABELS.find(([k]) => k === b.key)?.[1] ?? (b.fusion ? "Fusion" : b.steps[0][0].name),
    steps: b.steps,
  }));
  const standalone = tools.filter((t) => !inLine.has(t.id)).sort(byRarityThenName);
  return { lines, standalone };
}

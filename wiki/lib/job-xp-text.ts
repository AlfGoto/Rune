import { blockName, type JobDetail } from "./data";
import { RARITY_IDS } from "./rarity-ids";

// How each Job gives XP, in plain sentences. What the code does is written in docs/jobs/ (checked against
// KillXpListener, KillWeapon, CatchXpListener and the movement XP); every number comes from the exported
// `xpRules` (wiki/data/jobs/<id>.json), never typed here.

const RARITY_ORDER = ["junk", ...RARITY_IDS];

export const fmt = (n: number) => n.toLocaleString("en-US", { maximumFractionDigits: 2 });

const minutes = (seconds: number) => `${fmt(seconds / 60)} minutes`;

/** True for the Jobs whose XP is not a table of blocks. */
export function isBlockJob(job: JobDetail): boolean {
  return Object.keys(job.blockXp ?? {}).length > 0;
}

/** The rules every block Job shares. */
function blockLines(job: JobDetail): string[] {
  const lines = [
    "Only blocks you break yourself give Job XP. Explosions (TNT, creepers) give none.",
    "Blocks you placed give no XP. Blocks made by water or lava give none, except obsidian.",
  ];
  if (job.id === "farming") lines.push("A crop gives XP when it has grown, not when you planted it.");
  const top = Object.entries(job.blockXp ?? {}).sort((a, b) => b[1] - a[1])[0];
  if (top) lines.push(`The best block is ${blockName(top[0]).toLowerCase()}: ${top[1]} XP.`);
  return lines;
}

/** Kills: the last hit decides the Job (Combat or Archery). The rest of the rules are the same. */
function killLines(job: JobDetail): string[] {
  const rules = job.xpRules;
  const lines =
    job.id === "combat"
      ? [
          "A kill gives Combat XP when the last hit is from a sword, dagger, axe or trident (in melee, or a thrown Rune trident). The vanilla wooden sword counts too.",
          "Fists and a vanilla trident give nothing. Arrow kills give Archery XP instead.",
        ]
      : [
          "A kill gives Archery XP when the last hit is an arrow from a bow or a crossbow, a rocket from a Rune crossbow, or a laser from a wand.",
          "A mob killed in melee gives Combat XP instead.",
        ];
  lines.push(
    "A Rune that hurts by itself (Zap, Ground Slam...) counts for the weapon in your hand: Archery with a bow, crossbow or wand, Combat with anything else.",
  );
  lines.push("The XP depends on the mob. Mobs not listed on the XP tab give none. Creative gives none.");
  if (rules?.dangerBonusPercent != null) {
    lines.push(`The XP grows by ${fmt(rules.dangerBonusPercent)}% for each Danger Level where the mob stands, with no cap.`);
  }
  if (rules?.spawnerPercent != null) {
    lines.push(`A mob from a spawner (or a Trial Spawner) gives ${fmt(rules.spawnerPercent)}% of its XP.`);
  }
  const repeat = rules?.repeat;
  if (repeat) {
    lines.push(
      `Farming one spot gives less: the first ${repeat.freeKills} kills within ${repeat.radius} blocks in ${repeat.windowSeconds} seconds are full, then each kill loses ${fmt(repeat.stepPercent)}%, down to ${fmt(repeat.minPercent)}%.`,
    );
  }
  if (rules?.slimeMinSize != null) {
    lines.push(`Slimes and magma cubes smaller than size ${rules.slimeMinSize} give nothing.`);
  }
  return lines;
}

function fishingLines(job: JobDetail): string[] {
  const xp = job.xpRules?.catchXp;
  const lines = [
    "Every catch in a Fishing Spot gives XP. A catch anywhere else gives none. Creative gives none.",
    "The better the Rarity of the catch, the more XP. A vanilla item counts as Common. Junk gives a little.",
  ];
  if (xp && Object.keys(xp).length > 0) {
    const list = RARITY_ORDER.filter((k) => xp[k] != null).map((k) => `${blockName(k)} ${fmt(xp[k])}`);
    if (list.length > 0) lines.push(`XP per catch: ${list.join(", ")}.`);
  }
  return lines;
}

function agilityLines(job: JobDetail): string[] {
  const rules = job.xpRules;
  const lines = [
    "XP is the distance you really travel: walking, sprinting, jumping, climbing, swimming, boats, mounts and gliding.",
    "Being pushed or carried gives nothing: water currents, bubble columns, pistons, knockback. Minecarts give nothing. A passenger earns nothing.",
  ];
  if (rules?.xpPerBlock != null) lines.push(`Every block gives ${fmt(rules.xpPerBlock)} XP, whatever the way you travel.`);
  if (rules?.areaRadius != null && rules.fullXpSeconds != null && rules.noXpSeconds != null) {
    lines.push(
      `Circles and loops do not pay: after ${minutes(rules.fullXpSeconds)} within ${rules.areaRadius} blocks the XP drops, to nothing at ${minutes(rules.noXpSeconds)}. Leave the area and it comes back.`,
    );
  }
  lines.push("There is no XP message in the action bar: level-ups still show, and the Codex shows your progress.");
  return lines;
}

/** How the Job gives XP, true for this Job. */
export function xpLines(job: JobDetail): string[] {
  switch (job.id) {
    case "combat":
    case "archery":
      return killLines(job);
    case "fishing":
      return fishingLines(job);
    case "agility":
      return agilityLines(job);
    default:
      return blockLines(job);
  }
}

/** The "Good to know" box: the XP rules, then the Account XP rate. */
export function goodToKnow(job: JobDetail): string[] {
  const lines = xpLines(job);
  if (job.accountRate != null) {
    lines.push(`Every ${job.name} XP also feeds your Account XP, at a rate of ×${job.accountRate}.`);
  }
  return lines;
}

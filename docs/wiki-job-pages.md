# Wiki: Job pages (decisions)

Issue #1146. Small decisions, all about what a Job page shows.

- **One rule for a Job's Runes:** a Rune belongs to a Job if it names the Job in `jobs`, or fits one of the Job's tools. `getRuneJobs` holds the rule. `getJobRunes` and the `/runes` Job filter both use it, so they always agree.
- **Tool tabs** (`JOB_TOOL` in `wiki/lib/data.ts`): Combat = Weapons (`sword_like`), Archery = Weapons (`bow_like`, `wand`), Fishing = Rods (`fishing_rod`). Agility has no tool, so no tab: it only lists its own Runes.
- **XP tab:** a Job with a block table is "XP per block". Combat, Archery, Fishing and Agility have a plain **XP** tab: how the Job gives XP, a table (mobs, for kills), then the Level curve.
- **Texts are checked in the code** (`KillXpListener`, `KillWeapon`, `CatchXpListener`, the movement XP). Their numbers are exported in `xpRules` of `wiki/data/jobs/<id>.json` (`JobsExporter`), never typed in the site.
- **Combat XP:** sword, dagger, axe, trident (melee or thrown Rune trident), vanilla wooden sword. **Archery XP:** arrows from a bow or crossbow, a Rune crossbow's rocket, a wand's laser. So the Job descriptions say "sword, dagger, axe or trident" and "bow, crossbow or wand".
- **Never again:** `wiki/scripts/check-job-tabs.mjs` fails when a playable Job shows no Rune, or has tools or armor in the data with no tab.

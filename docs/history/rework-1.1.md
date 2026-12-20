> **Archived 2026-12-20: the 1.1 rework is done** (every map closed). Agents: do not read this file unless a doc points to a D-number. The current rules live in the topic docs; what is still open is in `docs/design-decisions.md`, "Later".

# Rune 1.1 rework

**Status: design done (grilling with Alfred, 2026-12-12, D1–D42; D43–D47 from the audit, `docs/audit-1.1.md`). D4 (Specialist Runes removal) is built. Next: the other "1.1 – Removals".**

1.0 = every issue of the maps Step 1, Step 2, Wiki, Excavation and Farming (all closed 2026-12-12).
1.1 = a big rework based on Alfred's playtest notes.

**Rule for agents:** when this file and an older doc disagree, **this file wins**. Once a decision here is fully built, the older doc is updated and the decision moves to `docs/history/rework-1.1-built.md` (partly built: mark the part built here). This keeps the file short: every agent reads it.

## Order of work (Alfred, item 13)

1. **Remove** what Alfred does not want (biome mechanics, Specialist Runes…).
2. **Do not build anything new yet.** Audit the code: duplicates, missing frameworks/services, anything to improve, including the services the new ideas below will need.
3. **Better docs for AI agents**, and every context file updated so it shows 1.1, not the past.
4. Then the new features. Features that need visuals get a **design ticket before the implementation ticket** (item 33).

## Items

Status: ⏳ to discuss · ✅ decided · ❌ dropped · 🔜 later (not in 1.1).
Numbers are the line numbers of Alfred's list.

### A. Removals
- ✅ **1. Remove everything biome-based.** "Nobody will play these mechanics." → decided: D1, D3
- ✅ **21. Remove Specialist Runes.** No interesting gameplay. → D4 ***(built)***

### B. How we work
- ✅ **13. Remove → audit → frameworks/services → AI docs → context update** (see Order of work). → D42
- ✅ **33. Design ticket before implementation** for anything with visuals.
- ✅ **18. More visible effects** for Runes (area Actives especially). Using Runes must look cool.
- ✅ **35. Cross-Job mechanics** when we design new Jobs (e.g. the Allay can also fish).

### C. Armor
- ✅ **2. Armor by rarity lines** (→ D6, D7, D8), not by Job: several armor lines, each Common → Uncommon → Rare → …, each line with its own effects getting stronger with rarity. Recipes use materials of the 4 current Jobs, never all 4 at once. OK if it gets broken at the end.
- ✅ **16. Enchantment Runes for armor** (→ D16, D17, D18) (Protection, Feather Falling…), rarer for stronger ones.
- ✅ **17. Zap Armor Rune** (→ D19): a zap at a nearby enemy (8 blocks) every second, Rank = damage. Fits every piece; 4 pieces = 4 zaps spread over the second, each with its own Rank. Particle animation.

### D. New Runes and Rune ideas
- ✅ **3. Till Rune** (→ D26): tills a big area at once; Rank raises area and cooldown?
- ✅ **5. Worm Form Rune** (→ D24, D25; was "Earthworm") (shovel, Epic, Active, 4 Ranks): player becomes 1 block tall, double speed (Player speed Runes apply), auto-step like horses. Duration 5 / 10 / 15 s, Rank 4 = toggle. 30 s cooldown after the effect ends. Invisible player + a brown block worm that follows them (D25). A Relic with the max effect built in: the God Emperor of Sand. ***(built)***
- ✅ **6. No-trample Rune** (→ D27): Epic, 1 Capacity Cost, jumping on farmland never breaks crops. ***(built)***
- ✅ **8. Boomerang on pickaxe and shovel too** (→ D20 ***(built)***), with Ranks for range (5 / 6 / 8 / 10, then +2 per Rank, no Max Rank). Never mines a block the tool could not harvest. Later: combo with Multishot (Archery).
- ✅ **9. One Replant Rune** (→ D21) for trees and crops, taking saplings and seeds from the inventory (always the right ones).
- ✅ **10. Ender chest size Player Rune** (→ D28); shrinking drops the items of the lost slots. Maybe hard.
- ✅ **12. Health bar Rune** (→ D29): see mob/player health above their head. ***(built)***
- ✅ **15. Rune versions of every vanilla enchantment** (what is missing?). → D17, D18 (tools and armor covered; weapon enchantments come with their Jobs)
- ✅ **31. Allay Runes** (→ D34…): one Allay follows the player and takes the effects of all its Runes (damage around it, mines ores…). Player Runes and Tool Runes (bow: shoots where you shoot; sword: carries your sword). Max 10 blocks away, follows across dimensions, can never be duplicated. Own Rune look. Each Job can unlock Allay Runes.
- 🔜 **14. Sword Runes** (with the sword Job): a sword planted on the ground that hits an area; damage, attack speed, crit Runes.

### E. Rune system changes
- ✅ **4. Recharge becomes a Player Rune** and reduces the cooldown of every Active Rune (all tools). → D5
- ✅ **7. Rune transmutation block** (→ D22, D23): put in 3 different Runes of the same Rarity → get 1 random Rune of that Rarity.

### F. World
- ✅ **11. Very hostile nights** (→ D30–D33): mobs get much, much stronger at night.

### G. Platform
- ✅ **19. Support as many Minecraft versions as possible** (with Paper?), or else an alert when a new version comes out. → D38

### H. Fixes and polish
- ✅ **20. Multiplying effects (Fortune, Cornucopia Hoe) never on player-placed blocks.** → D39
- ✅ **22. Missing textures**: Repair Kit, Mending Rune, Renewal Rune.
- ✅ **23. Codex Job tab**: click a Job in the Codex → a page with its unlocks (the advancement Unlock Tree is not enough). Crafting recipe on hover, only if easy. ***(built, D41-23; one row per item, hover = the item's own tooltip, click = the recipe in a read-only crafting table window; no Caches in the Codex, the Unlock Tree or the wiki Job pages: every Job gives them, the wiki links to Rune Caches)***
- ✅ **24. Wiki**: 404 on the pickaxe and armor tabs of Jobs; make unlocks clickable (link to the tool page). ***(built, D41-24: each unlock row links to its gear or Component page; the build check fails on a dead link)***
- ✅ **25. Test items still show in the recipe book.**
- ✅ **26. Every Quest gives a Cache; Job advancements (Milestone Caches) more often.** *(The Unlock Tree part is dropped: no Caches there, see item 23.)*
- ✅ **27. How does Quest refresh work?** (question, answer below)
- ✅ **28. Wiki icons**: favicon = Codex, item pages use the item as icon.
- ✅ **29. Broken shows on the first line** of the tooltip.
- ✅ **30. Fallen sand gives no XP** (bug?).
- ✅ **32. A "?" button in the Codex** that opens the wiki *(built)*.
- ✅ **34. Shorter hover texts**: no "Right-click", no repetition; remove Rune slots and Capacity from tool/armor tooltips (visible in the loadout menu).

## Facts found (for the discussion)

- **27, Quest refresh (today):** Quests never reset on a timer. A player always has 3. Finishing one draws a new one at once. A **Reroll Token** replaces one Quest: 1 earned per world day, max 3 held.
- **30, fallen sand (today):** decided in #324: a sand or gravel block that lands is tagged `placed`, so it gives 0 XP. Natural gravel that collapses gives 0 too. So it is the rule, not a bug.
- **1, what is biome-based today:** Places (`gameplay.places`, `content.places`, `/rune where`); Affinity Runes; Sanctuary Runes; Affinity Traits on biome pickaxes (Lichen, Fiery, Emerald, Prismarine, Echo → Worldpick), biome axes (Birch, Spruce, Poplar, Jungle, Crimson, Warped, Acacia, Cherry, Mangrove, Pale Oak, Chorus → Yggdrasil), biome shovels and hoes (Desert, Nether, Ocean hoes; Gaia, Fulgurite shovels…); hoe Affinity (+1 drop chance); Place Quests (Mining, Excavation, Farming); Finds that drop only in some biomes (Seashell on beaches, Truffle in podzol…).

## Decisions

_Fully built decisions (D3, D4, D5, D6, D11, D12, D13, D14, D16, D17, D19, D20, D21, D24, D25, D26, D27, D29, D45) moved to `docs/history/rework-1.1-built.md`. Their content now lives in the normal docs; read the archive only to look up a D-number._

### D1. Biome gear is deleted (Q1, 2026-12-12)
- ***(built for the biome pickaxes + Worldpick, #533; the biome axes + Yggdrasil, #541; and the biome hoes and shovels, with Demeter's Hoe and Gaia's Shovel, #535)***
- **Every biome Rune Tool is deleted**, not reworked: the biome pickaxes (Lichen, Fiery, Emerald, Prismarine, Echo), the biome axes (Birch, Spruce, Poplar, Jungle, Crimson, Warped, Acacia, Cherry, Mangrove, Pale Oak, Chorus), the biome hoes and shovels, and their combined Legendaries **Worldpick** and **Yggdrasil**.
- Why: "those tools were really underwhelming."
- New tools (and maybe new Legendaries) will be designed later, after the audit. Not now.

### D2. No migration for removed items (Q2, 2026-12-12)
- Nobody plays Rune on a real server yet. Removed items (Rune Tools, Runes) are simply deleted from the code.
- **No conversion or migration code.** A removed item left in a test world just stays dead (or the world is reset).

### D7. Shape of an armor line (Q6, 2026-12-12)
- **Armor line** = a named theme with a **full 4-piece set (helmet, chestplate, leggings, boots) at every Rarity**, Common → Legendary: 20 pieces per line.
- Each Rarity piece is an **Upgrade** of the same piece one Rarity below (Runes carry over, as for every Upgrade).
- Each piece has its own Trait; the line's effects get stronger with Rarity. OK if it gets broken at Legendary.
- **No set bonus** (not chosen).
- Recipes use materials of the 4 current Jobs, **never all 4 in one line**.
- **Unlock (Alfred, 2026-12-13): one Job per line**, even if its recipes use another Job's materials: **Bulwark → Mining, Storm → Woodcutting, Gale → Farming, Verdant → Excavation**.
  - **Common pieces are Starter Recipes** (known from the start: new players need armor).
  - Uncommon → Legendary unlock by that Job's Level (levels = small decision, like that Job's tools of the same Rarity). Legendary pieces need **no Blueprint**.
  - ***(built: Bulwark, all 20 pieces, Mining 5 / 10 / 18 / 22: Epic = tungsten ingot, Legendary = Crystallized Soul. See `docs/armor-lines.md`.)***

### D8. Four armor lines (Q7, 2026-12-12)
| Line | Role | Effects (stronger with Rarity) | Materials |
|---|---|---|---|
| **Bulwark** | Tank | Protection, knockback resistance, thorns | Mining + Excavation |
| **Gale** | Movement | Speed, jump, no fall damage | Woodcutting + Farming |
| **Storm** | Damage | Harder hits, lightning on hit *(built: all 5 Rarities)* | Mining + Woodcutting |
| **Verdant** | Survival | Regeneration, less hunger, healing from food, extra saturation from eating (boots) | Farming + Excavation |
- Names and exact effects can be tuned. Numbers per piece = small decisions.
- ***(built, partly)***: **Gale**, **Storm** and **Verdant** (all 5 Rarities, 20 pieces each; D7 to D9 wait for the other lines), see `docs/armor-lines.md`. Epic and Legendary for the other lines come in their own tickets.

### D9. Rare Job materials gate the top armor tiers (Alfred's idea after Q7, being designed)
- Idea: every Job has **rare materials** you only get by investing time in it; the high Rarities of the armor lines (and maybe some existing tools) need them.
- Proposed by Alfred:
  - **Tungsten** back in world generation, **really rare**: drops a raw chunk, smelts into an ingot, has a block form. For the high tiers of Bulwark (the tank line).
  - **A rare drop for each crop** ("just seeds for now": to clarify).
  - **Golden Sapling**: sometimes a dropped sapling is golden. It cannot be planted; it is a rare crafting component.
  - Excavation already has this: **Finds**.

### D10. Find = every Job's rare drop (Q8, 2026-12-12)
- **Find** is no longer Excavation-only: every Job can have Finds, with **one shared engine** (chance per block, sound + particle, ×0.25 for blocks broken by an area effect).
- Each Job sets its own chances and rules: Finds are **not** equally present in every Job.
  - **Excavation:** Finds are frequent and central, because shovel blocks have no valuable vanilla drop, so Excavation gear needs custom ingredients.
  - **Woodcutting:** may need the same (wood alone is cheap): to decide when its new gear is designed.
  - **Other Jobs:** Finds are rare and mostly gate the high armor and gear tiers.
- Raw tungsten counts as a Mining material (it comes from an ore, not a random roll).

### D15. Rare materials in existing tools (Q13, 2026-12-12) ***(built for the axes)***
- Surviving Rune Tool recipes can use rare materials, **only of their own Job** (a pickaxe uses tungsten, an axe a Golden Log or Golden Sapling, a hoe golden seeds, a shovel Finds).
- A rare material **replaces** an ingredient that is **as rare or less rare** (e.g. a diamond), it is never just added on top.
- Which recipes: small decision for agents (mostly Epic and Legendary). Components stay unchanged.
- **Hoes done:** Cornucopia (melon block → Golden Melon Seeds, pumpkin → Golden Pumpkin Seeds), Scythe (diamond block → Golden Wheat Seeds). Shovels need nothing.
- **Pickaxes done:** Obsidian, Tunneler, Ender: 2 diamond blocks → 2 tungsten blocks (Epic = Epic). Redstone, Geode, Briseroc, Worldheart unchanged (no equal-or-less-rare ingredient to swap).

### D18. Armor enchantment Runes (Q15, 2026-12-12)
| Rune | Fits | Rarity |
|---|---|---|
| Protection *(built: Max Rank 5, 4% per Rank, adds to the typed ones, one 80% cap per damage type)* | any armor piece | Common |
| Fire / Blast / Projectile Protection *(built)* | any armor piece | Uncommon |
| Respiration ***(built: Max Rank 3, oxygen bonus attribute +1 per Rank, D46)*** | helmet | Uncommon |
| Aqua Affinity ***(built: on/off, submerged mining speed attribute +0.8 = normal speed, D46)*** | helmet | Uncommon (on/off, 1 Rank) |
| Unbreaking ***(built: tools + every armor piece, same numbers, Uncommon; `UnbreakingListener` also handles armor wear)*** | + every armor piece | Uncommon |
| Soul Speed | boots | Uncommon ***(built: Max Rank 3, +30% movement efficiency per Rank on soul sand / soul soil, attribute layer, D46)*** |
| Feather Falling *(built)* | boots | Rare |
| Thorns | any armor piece | Rare ***(built: Max Rank 3, Rank = Thorns level, plain listener, D46)*** |
| Depth Strider | boots | Rare ***(built: Max Rank 3, +20% water movement efficiency per Rank, attribute layer, D46)*** |
| Swift Sneak | leggings | Rare ***(built: Max Rank 3, +0.1 sneaking speed per Rank, attribute layer, D46)*** |
| Frost Walker | boots | Epic ***(built: Max Rank 2, radius = 2 + Rank, plain listener, D46)*** |
- Every one **scales with Rank**.
- **Rule (Alfred):** a Rune that fits **only one piece** is **less common and scales less**; a Rune that fits many places (Unbreaking, Protection) is more common. Exact numbers and Max Ranks = small decisions.
- Mending already fits armor.

### D22. Transmutation at the enchanting table (Q18, 2026-12-12) ***(built)***
- **Transmutation**: 3 **different** Runes of the **same Rarity** → 1 random Rune of that Rarity.
- Done at the vanilla **enchanting table** (disabled until now): right-click opens a Drawn menu with 3 inputs + 1 output. No Custom Block slot used.
- Needs a **design ticket** (menu) before the implementation ticket.
- Replaces "Transmuting postponed (future Rune Altar)" in `docs/design-decisions.md`.

### D23. Transmutation and Ranks (Q19, 2026-12-12) ***(built)***
- Inputs can be **any Rank**. The output gets the **lowest Rank of the 3 inputs** (capped at the result's Max Rank).
- The result is **never one of the 3 input Runes**. Test Runes and Runes with no drop source are never a result.

### Fact (2026-12-12): Rune Caches already drop in every gathering Job
- Woodcutting, Excavation and Farming Job Actions already roll a Rune Cache, same rule as Mining: chance = **Job XP × 0.05%** (shared `CacheDropListener`, `caches` in config). Low-XP blocks are just rare: dirt ≈ 1/6,700, wheat 1/2,000, oak tree ≈ 1%, while a diamond ore is 1.5%. Drop rates are tuned with item 26.

### D28. Ender chest Rune (Q24, 2026-12-12)
- Player Rune, **Rare**, **+1 ender chest row per Rank**. Opening an ender chest shows a bigger plain chest view (no Drawn menu); the extra items are stored in the player's data.
- Alfred wanted no Max Rank **if possible without a custom interface**. A plain chest view stops at 6 rows, so **Max Rank 3** (3 + 3 = 6 rows). More rows would need pages = a custom interface: not now.
- **The Rune cannot be removed or lowered while the rows it would remove hold items**: the Rune menu refuses with a message ("Empty your ender chest's extra rows first"). Nothing is ever dropped or lost.
- Name: small decision.

### D30. Mob strength scales with distance from spawn (Q26, 2026-12-12) ***(built: stats)***
- **Not** with the player's Account Level: "mobs that grow with you are not fun". Players must feel they get stronger.
- Mobs get stronger **the farther they are from the world spawn**.
- **The Nether scales faster** than the Overworld; **the End scales like the Overworld**.
- Exact curve = small decision (config). What "stronger" means and when it applies: next questions.

### D31. When the boost applies (Q27, 2026-12-12) ***(built: stats)***
- The distance boost is **always on, everywhere** (day and night, every dimension).
- In the **Overworld, night adds an extra boost** on top of the distance boost.
- Nether and End: distance boost only (no night there); the Nether's curve is steeper (D30).

### D32. What gets stronger (Q28, 2026-12-12) ***(built: stats + speed cap + mob types)***
- **Stats:** more health, more damage, faster. **Speed is capped**: never faster than a **baby zombie** (the fastest allowed), so it stays playable.
- **More kinds of mobs** spawn in boosted areas: ravagers, illagers (pillagers, vindicators, evokers…) and other mobs that don't normally spawn there.
- **No extra reward** (vanilla XP, Caches) for now: it comes with the sword / bow Jobs.
- 🔜 Special mob abilities: later (with Combat).
- **Caves: no night bonus.** In the Overworld, a mob underground gets the distance boost only (not too strong in caves). "Underground" = small decision (e.g. no sky light where the mob spawns).
- No more spawns overall (lag).

### D33. Danger Level (Q29, 2026-12-12) ***(built: Danger Level + mob types)***
- **Danger Level** = one number for a spot: distance from the world spawn, × the dimension's curve (Nether steeper, End = Overworld), + a night bonus in the Overworld (not underground). Every mob boost reads it.
- **Mob stats** grow with it (D32 caps). **New mob types unlock by Danger Level**, one list per dimension: near spawn = vanilla only; farther = some pillagers; very far = vindicators, evokers, ravagers… The table (mob → minimum Danger Level, dimension) lives in config; values = small decision.
- Admin/test command `/rune danger`: shows the Danger Level where you stand.
- **Danger is everywhere** (Alfred): flat **base** Danger Level, never changes with the player: 20 in the Overworld and End, 50 in the Nether (keeps Nether ≥ 2x Overworld at night everywhere). Mobs at the spawn by day: ×2 health and damage. A new player at spawn must play safe for the first hour. See `docs/danger.md`.

### D34. The Allay is in 1.1 (Q30, 2026-12-12) ***(partly built: Allay service only)***
- **Full Allay system + a first batch of Allay Runes for the 4 current Jobs** (and general ones) in 1.1.
- Bow, sword and fishing Allay Runes come with those Jobs (cross-Job mechanics, item 35).
- Alfred's idea, kept: an Allay Rune that **gives you every item dropped within X blocks of the Allay** ("a lot of potential").

### D35. First Allay Runes and the "never underwhelming" rule (Q31, 2026-12-12)
- **Rule (Alfred): Allay effects must never be underwhelming.** Players pay Capacity for them. Prefer strong, visible actions ("every 5 s it mines X exposed ores", Rank = X) over small passive boosts. **No mostly-passive Allay Runes.**
- While doing an action, **the Allay may fly away from the player** (beyond its normal follow distance), then comes back.
- First batch (names and numbers tunable, all following the rule above):

| Rune | Job | What the Allay does |
|---|---|---|
| Allay Collector | general | Gives you every drop within X blocks of the Allay: **block and mob drops only, never items a player threw** |
| Allay Guardian | general | Zaps hostile mobs near it, several per volley at higher Ranks ***(built)*** |
| Allay Prospector ***(built)*** | Mining | Flies to nearby ores and outlines them through walls |
| Allay Miner ***(reworked, 2026-12-13)*** | Mining | **One exposed ore per trip** (nearest, touching air). **Rank = cooldown: 5 / 4 / 3 / 2 / 1 s.** The pickaxe's effects apply (D37) |
| Allay Leaf Clearer ***(built)*** | Woodcutting | When you fell a tree, clears its leaves in seconds (drops collected) |
| Allay Forester | Woodcutting | Replants saplings from your inventory where you felled trees |
| Allay Digger | Excavation | **One natural shovel block per trip** near where you dig. Rank = cooldown 5 → 1 s. The shovel's effects apply (D37) ***(built)*** |
| Allay Harvester | Farming | **One mature crop per trip** (replants with your seeds). Rank = cooldown 5 → 1 s. The hoe's effects apply (D37) ***(built)*** |
| Allay Gardener | Farming | **One crop grown one stage per trip** (bone meal rule: ×0.25 XP). Rank = cooldown 5 → 1 s ***(built)*** |

- **Names (Alfred, 2026-12-13): every Allay Rune is called "Allay …"** so players see at once what it is (ids `allay_<name>`). Pickaxe Bird became **Allay Miner**; Allay Prospector no longer clashes with the Excavation Prospector Rune.
- ❌ **Treasure Nose** (more Find chance) is dropped: not fun, too passive.

- **Hotbar rule (Alfred, 2026-12-13):** a Tool Allay Rune works from **anywhere in the hotbar** (plus offhand), not only the main hand. Broken tools never count. Allay Miner mines with that pickaxe (Harvest check, Fortune, Smelt, Mastery, Job XP from it) whatever the player holds. Same Rune on several tools: highest Rank, then held, then lowest slot; Ranks never add up. Applies to every future tool Allay Rune. Normal Tool Runes stay main-hand.

### D36. Where Allay Runes go (Q32, 2026-12-12) ***(built: Allay service + `test_allay`; no Allay Runes yet)***
- An Allay Rune fits **the player, an armor piece or a tool, depending on the Rune** (its Fits, like any Rune).
- **There is one Allay per player.** It appears while at least one Allay Rune is active and leaves when none is: a Player Rune is always active, an Armor Rune while the piece is worn, a Tool Rune while the tool is in the hotbar (see D35 hotbar rule).
- The Allay does the effects of **all** active Allay Runes at once (one Allay, not one per Rune).
- Fits of the first batch = small decision. Suggestion: Pickaxe Bird → pickaxe, Leaf Clearer and Forester → axe, Digger → shovel, Harvester and Gardener → hoe, Collector and Guardian → player or armor.
- Allay Runes have their own Rune look (different from other Runes) so they are easy to spot.
- From Alfred's list: the Allay stays within 10 blocks (except during an action, D35), follows the player across dimensions, and can never be duplicated, captured or killed for loot.

### D37. The Allay's work counts as the player's (Q33, 2026-12-12) ***(built: the Allay action + `Options.ALLAY` breaks, with Allay Miner; other Allay Runes follow)***
- A block the Allay breaks (Pickaxe Bird, Digger, Harvester…) counts **as the player's**: full Job XP, Cache roll, Mastery for the tool the Rune sits on, and that tool's Fortune / Smelt. Finds roll at **×0.25** (like area effects). **No durability** cost.
- Only natural blocks: placed blocks give 0, as everywhere. Gardener growth counts as bone meal (×0.25).
- **The tool's effects apply (Alfred, 2026-12-13) ***(built, with Allay Miner)***:** an Allay break is **a break with the tool's effects**, as if the player mined it. The tool's Trait and every **passive** break Rune (Veinminer, Fortune / Smelt, area or chance effects) run from it. Allay Miner + Veinminer = the Allay mines a whole vein.
  - **Active Runes** (right-click) never fire from the Allay. **Allay Runes never trigger from an Allay break** (no loop).
  - Built once in `BlockBreaker`: the Allay's first break is `BreakCause.ALLAY` (`startsArea` is true, unless the player sneaks: sneaking mines one block); every block an effect then breaks is `ALLAY_EFFECT` (still the Allay's: drops to your inventory, no durability, Finds ×0.25, starts nothing more). Allay Digger and Harvester get it for free.

### D38. Many client versions through ViaVersion (Q34, 2026-12-12)
- The server stays on the latest Minecraft version (ADR 0001 unchanged). **Players on other game versions join through ViaVersion + ViaBackwards** (free plugins the server owner installs).
- **README section "use ViaVersion + ViaBackwards": built** (`README.md`, "Other game versions").
- **No CI check** (Alfred, 2026-12-20: not worth Actions minutes on every PR). When a new Minecraft or ViaVersion version is out, Alfred asks Claude to update the server; Claude checks then that Rune starts with ViaVersion + ViaBackwards.
- To do: check what the resource pack shows on older clients (the audit decides how far to go).
- The new-version alert already exists: **Renovate opens a PR when Paper releases a new Minecraft version** (`gradle.properties`, `renovate.json`).
- Rune does not run on older **server** versions (not chosen: it would slow every feature).

### D39. Multiplying effects never on placed blocks (item 20, 2026-12-12)
- Rule (already in the docs): every effect that multiplies drops (Fortune, Smelt, Cornucopia's extra gourds, Triple Ores, bonus gems, future ones) does nothing on a block whose XP factor is not exactly 1 (placed, fluid-made, bone-meal, young crop). One rule: `BlockXpRules.mayMultiply`, read through `BlockOrigin` (F2 done).
- Fact: the code already checks it for Fortune, Smelt and Cornucopia (`BountifulGourdsListener`). If Alfred saw it happen, it is a bug to reproduce (which block, which tool): diagnose with the 5-causes method. The audit should make this one shared check so no new effect can forget it.

### D40. More Caches (Q35, 2026-12-12) ***(Quest part built; Milestone part later)***
- **A completed Quest gives a real Rune Cache item**, Rarity = Quest Tier (opened with the Cache reel). It **replaces** the direct loot roll. Job XP and Account XP rewards stay.
- **A Milestone Cache at every Job Level:** Common on normal levels; the current table on every 5th level (Uncommon at 10, Rare at 15–20, Epic, Legendary every 25…).

### D41. Polish items decided as Alfred wrote them (2026-12-12)
- **27, 30:** answered (facts above). Fallen sand giving 0 XP is the #324 rule, not a bug.
- **29** *(built)*: a Broken item shows **Broken on the first line** of its tooltip (red). `ItemRenderer` adds it; redrawn when the tool breaks and on the anvil result.
- **34** *(built)*: shorter tooltips: no "Right-click to use", no repetition, concise texts; **remove Rune slots and Capacity from Rune Tool and Rune Armor tooltips** (they show in the loadout menu). Keep every text within its width.
- **25** *(partly built: recipes and Runes only; items and Blueprints not yet)*: test items and test recipes never show in the recipe book.
  - One shared rule: `TestContent.isTest(id)` (an id starting with `test_`) for Runes, items, recipes and Blueprints.
  - **"Has a drop source" = "not a test Rune"** today: every other Rune is in the Cache and Quest pools by Rarity. `RuneRegistry.obtainable()` is the one place to change if a Rune without a drop source appears.
  - **Test armor** (`test_helmet`, `test_chestplate`, `test_leggings`, `test_boots`; Common) exists only to test armor Runes. Hidden like every `test_` id.
- **22** *(built)*: textures for the **Repair Kit**, **Mending** and **Renewal** Runes, made with Claude Design (the usual flow), with the other 1.1 textures.
- **23** *(built; Alfred's decision 2026-12-19)*: clicking a Job in the Codex opens a **Job page** with **one row per unlocked item** (recipe or Blueprint) and its Job Level, sorted by level. **Hover = the item's real tooltip** (name, Rarity, stats) plus one line "Lv N · Click to see the recipe". **Click = the recipe in a read-only vanilla crafting table window** (`RecipeView`, `InventoryType.WORKBENCH`): real ingredients (vanilla and Rune items) in the 3×3 grid, the result with its amount in the result slot; every click and drag is cancelled by `MenuListener`; Esc / E reopens the Job page on the same page (`RecipeViewListener`). Blueprint rows show the Blueprint's recipe the same way. (Replaces the text grid of glyphs, deleted.) **No Milestone Caches** in the Job page **nor in the Unlock Tree** (any Rarity); nor in the wiki Job pages (they link to Rune Caches). Needs a **design ticket** first (Drawn menu). The advancement Unlock Tree stays.
- **24:** wiki: fix the 404 on the pickaxe and armor tabs of Job pages; the items in a Job's unlocks link to their page.
- **28:** wiki icons: the default favicon is the Rune Codex; an item page uses that item as its icon.
- **32:** a **"?" button on the Codex main page**: clicking it sends the player a clickable link to the wiki (rune-minecraft.com). An inventory cannot open a URL itself.
- **18** *(built)*: rule: **using a Rune must look cool.** Every Active Rune and every area effect has visible feedback (particles, sound, animation). The audit lists the Runes that lack it.
- **33:** rule: anything with visuals (menus, textures, effects that need art) gets a **design ticket before its implementation ticket**.
- **35:** rule for future Job design: look for **cross-Job mechanics** (e.g. the Allay can fish with the Fishing Job; Multishot × Boomerang).
- 🔜 **14:** sword Runes come with the sword Job.

### D42. Delivery plan (Q36, 2026-12-12)
1. **Map "1.1 – Removals"** (wayfinder, small tickets): delete biome gear (D1), Affinity and Sanctuary (D3), Specialist (D4), the 4 Job armor sets and their mechanics (D6); renames to vanilla names (D17). Nothing new is built.
2. **Audit** (after the removals are merged): read the whole code, write `docs/audit-1.1.md`: duplicates, missing shared services, and what 1.1 features need (Allay service, Danger Level, Find engine for every Job, one shared "placed" check for drop multipliers, effect visuals helper, per-piece Zap timing…), ranked by value.
3. **AI docs:** reorganize `docs/` into short per-topic docs (`design-decisions.md` mixes decisions and build notes), update `CLAUDE.md` and `CONTEXT.md` so they show 1.1, not the past.
4. **Map "1.1 – Foundations"** (refactors from the audit), then **one map per feature group**: Armor Lines + rare materials, Allay, Danger Level, new Runes, Polish. Design tickets before implementation tickets.

Not adopted: a full-moon bonus to the Danger Level (proposed, not chosen).

### D43. Big area effects are spread over ticks (audit Q1, 2026-12-12) ***(breaks built; Allay Prospector scan built, other scans later)***
- Built: `BlockBreaker` queue, config `area.blocks-per-tick` (256). Each player's break takes turns block by block. `OreScan` / `SonarPing` scans are not spread yet.
- A multi-block break or scan has a **per-tick block budget for the whole server** (start ~256 blocks per tick, config). The rest runs on the next ticks.
- Every block still counts once: XP, Cache roll, Mastery, drops.
- Why: one tick is 50 ms. 1,500 blocks in one tick (Worldfeller, Harvest Moon, Eden) freezes the server for every player.

### D44. Broken armor gives no effects (audit Q2, 2026-12-12)
- A Broken Rune Armor piece gives **no Rune and no Trait effects** (and no protection), like a Broken tool. It keeps its Runes.
- Built for **tools** (F4): `ActiveEffects.tool` is empty for a Broken tool, so a Broken tool gives no Drop, Woodcutting, Detection, Speed or Find Rune. `DarknessRepair` still reads `ToolLoadout`, so it repairs a Broken tool.

### D46. No vanilla enchantments on items (audit Q4, 2026-12-12; replaced 2026-12-13)
- Armor enchantment Runes use **attributes** when one exists (Respiration, Aqua Affinity, Depth Strider, Swift Sneak, Soul Speed, Feather Falling).
- **No vanilla enchantments on items.** Thorns and Frost Walker are Rune code (a listener that reads the worn Rune total), never an item write.
- Why: a hidden enchantment lives on the item, so it caused bugs (anvil copy, loot Thorns overwritten, worn piece not synced).
- **Thorns (built):** melee hit on a player by a living attacker → chance 15% × level, 1–4 damage to the attacker, thorns sound and hit. No durability cost. Projectiles do not count.

### D47. Oldest client: 1.21.4 (audit Q5, 2026-12-12)
- Players can join from **1.21.4 up** through ViaVersion + ViaBackwards (items use the 1.21.4+ model format). Said in the README.
- **No legacy resource pack.**


# Allay (1.1)

**One Allay per player. It appears with an active Allay Rune, leaves without.** (D34, D36, D37)

## Rules

- **Appears** while at least one Allay Rune is active:
  - Player Rune: always.
  - Armor Rune: piece worn.
  - Tool Rune: **the tool is anywhere in the hotbar** (9 slots, plus main hand and offhand; not the rest of the inventory). A Broken tool never counts. (Alfred, 2026-12-13, D34/D35)
  - Several hotbar tools with the same Allay Rune: **Ranks do not add up**. The highest Rank is used; on a tie the held tool, then the lowest slot (`ActiveEffects.allayTool`).
  - Only Allay Runes work from the hotbar. Normal Tool Runes (Fortune, Veinminer...) stay main-hand only.
- **Leaves** when none is active, on quit, on plugin stop. Comes back on join.
- **One only.** The entity is not persistent and is marked. Minecraft may still save it with its chunk, so orphans are removed on load (crash, reload, chunk reload).
- **Stays within 10 blocks** (`allay.max-distance`), except during an action (later Allay Runes). Beyond it, it teleports back.
- **Follows across dimensions** (teleport when the world differs).
- **Never** hurt, killed for loot, leashed, captured in a bucket, given items, or duplicated.
- One Allay does the effects of **all** active Allay Runes.
- Its work counts as the player's (D37).
- Allay Runes have the Allay look (`RuneLook.ALLAY`). All are named "Allay …" (id `allay_<name>`).
- Hidden `test_allay` Rune: fits the player, no effect, to test the Allay alone.

Code: `gameplay.allay.AllayService` (see `docs/architecture.md`). Numbers: `config/allay.yml`.

## The 9 Runes (D35, Miner, Harvester, Gardener, Guardian and Prospector built)

| Rune | Job | What the Allay does |
|---|---|---|
| Allay Collector | general | Gives you every block or mob drop within X blocks of it (never thrown items) |
| Allay Guardian ***(built)*** | general | Zaps hostile mobs near it, several per volley at higher Ranks |
| Allay Prospector ***(built)*** | Mining | Flies to nearby ores and outlines them through walls |
| Allay Miner ***(built)*** | Mining | One exposed ore per trip; Rank = cooldown 5 / 4 / 3 / 2 / 1 s; the pickaxe's effects apply |
| Allay Leaf Clearer ***(built)*** | Woodcutting | When you fell a tree, clears its leaves in seconds |
| Allay Forester ***(built)*** | Woodcutting | Replants saplings from your inventory where you felled trees |
| Allay Digger ***(built)*** | Excavation | One natural shovel block per trip near where you dig; Rank = cooldown 5 → 1 s; the shovel's effects apply |
| Allay Harvester ***(built)*** | Farming | One mature crop per trip (replants with seeds from your inventory; none = no replant); Rank = cooldown 5 → 1 s; the hoe's effects apply |
| Allay Gardener ***(built)*** | Farming | One crop grown one stage per trip (×0.25 XP); Rank = cooldown 5 → 1 s |

Suggested Fits: Miner and Prospector → pickaxe; Leaf Clearer and Forester → axe; Digger → shovel; Harvester and Gardener → hoe; Collector and Guardian → player or armor.

## Small decisions (this ticket)

- Follow beat every 2 ticks (`Heartbeat`); hover within 3 blocks, fly at 0.35 blocks/tick otherwise.
- The Allay is spawned 1.5 blocks above the player; AI is off, the service moves it.

## The Allay action (D35, D37)

**One shared action: fly to the spot, act, fly back.** Code: `AllayService.send(player, spot, held, atSpot)`.

- The Allay flies to `spot` (it may go beyond `allay.max-distance`), runs `atSpot` when closer than `allay.arrive-distance`, then flies back. Normal follow resumes when it is home.
- **It keeps its tool.** It never goes back to empty hands after a trip.
  - When it appears, it already holds the item of one of its active Allay Runes (table below). Empty hands only if none has an item (Allay Collector alone).
  - `held` goes in its main hand when a trip starts and **stays** after the trip. It switches only when a new action needs a different item (iron pickaxe → iron axe). Null `held` = keep what it holds.
  - Each Allay Rune module registers its item with `AllayService.registerHeld(effectId, item)`.
  - Display only: drop chance 0, can't be taken (interaction is cancelled), never changes what is broken (the break uses the hotbar tool that has the Rune).
  - Never picks up items: `setCanPickupItems(false)`, AI off, and `EntityPickupItemEvent` is cancelled for it, whatever it holds.
- One trip at a time per player (`busy`). No Allay or already busy: `send` returns false.
- Safety: a leg longer than `allay.action-timeout-beats` beats (2 ticks each) ends; the normal follow teleports it back if too far.
- A trip is cancelled on world change, quit or Allay removal; `atSpot` then never runs.

## Its breaks count as yours (D37, built)

`BlockBreaker.breakAll(player, blocks, Options.ALLAY)`: breaks as the player with the **tool that has the Rune** (hotbar; `breakAll(..., Options.ALLAY, slot)`). The tool is swapped into the main hand only during each synchronous break and put back in the same tick, so the hand never visibly changes.

- **A break with the tool's effects (D37):** the Allay's first break is `BreakCause.ALLAY` and `BlockBreaker.startsArea` is true for it, so the tool's passive break effects run. Their blocks become `ALLAY_EFFECT` (decided once in `BlockBreaker.breakAll`, so Digger and Harvester get it for free).
- Full Job XP, Cache roll, Mastery of that tool, its Fortune / Smelt.
- Finds ×0.25. **No durability.** Harvest check (never breaks what the tool can't harvest).
- Natural blocks only: placed, grown and fluid-made blocks are never picked.
- **Drops go to your inventory** (Route stage of `DropPipeline`, after Fortune / Smelt). Inventory full: the rest drops **at your feet**, never at the far spot. Vanilla XP goes to you too.
- **Replants** (Harvester built, Forester not yet) use `Replanter`: the seed or sapling comes **from your inventory**, never from the harvested drops. None = no replant.

## What the Allay holds (small decision, change if wrong in game)

Shown when it appears and kept after each trip. It switches only when another Rune's action needs another item.

| Rune | Holds |
|---|---|
| Allay Miner ***(built)***, Allay Prospector ***(built)*** | iron pickaxe |
| Allay Leaf Clearer | iron axe |
| Allay Forester | the sapling it plants |
| Allay Digger | iron shovel |
| Allay Harvester | iron hoe |
| Allay Gardener ***(built)*** | bone meal |
| Allay Guardian | iron sword |
| Allay Collector | nothing |

## Allay Forester (D35)

- Rare, axe, Woodcutting. Rank 1-4 = X saplings planted per felled tree. Config `runes.allay_forester`.
- On `TreeFelled`, if the axe has the Rune, the Allay is free and the inventory holds the matching sapling:
  - the Allay flies to the stump, then plants with `Replanter` (sapling from the inventory, never from drops);
  - one on each base log first (a 2x2 dark oak gets 4 whatever the Rank), then extra ones on free soil within `spot-radius` (4) of the stump, nearest first, up to X in all;
  - no sapling = nothing. It holds an oak sapling when it appears, then the sapling it planted.
- Look: `allay_forester` preset (happy villager particles, bone meal and Allay sounds).
- Small decisions: Rare, 4 Ranks, radius 4. Same sapling as Replant (`ReplantRules.saplingFor`).
- Item texture: `allay_forester` item definition, Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

## Allay Leaf Clearer (D35, built)

- Rare, axe, Woodcutting. **Rank 1-4 = radius 4 / 5 / 6 / 7 blocks** around the stump, up to `height` (24) blocks up, at most `scan-cap` (1500) leaves (the whole area is scanned, sorted by distance, then cut: the nearest are kept). The scan is spread over ticks (`slice` = 500 blocks per tick, never loads a chunk, D43). Config `runes.allay_leaf_clearer`.
- On `TreeFelled`, if the axe has the Rune and the Allay is free: it flies to the stump, then breaks every **natural** leaf (never player-placed ones), nearest first, with `BlockBreaker.breakAll(..., Options.ALLAY)`. `BlockBreaker` spreads big breaks over ticks, so it clears in a few seconds.
- Drops and XP go to you (Allay break). **Leaf Finds (Golden Sapling) roll x0.25** (area break). No durability used. As for any Allay break (D37), the axe's effects apply to the leaves, so **Orchard and Golden Bough fire**; a big tree can give many golden apples (tune in config later).
- Look: `allay_leaf_clearer` preset (chime, leaf sound, green particles). It holds an iron axe.
- Small decisions: Rare, 4 Ranks, radius 4-7, height 24.
- Item texture: `allay_leaf_clearer` item definition, Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

## Allay Collector (D35, built)

- Epic, general. **Fits: Player, any armor piece.** Rank 1-5 = X = 8 / 12 / 16 / 20 / 24 blocks. Config `runes.allay_collector`.
- Every **block drop** and **mob drop** within X blocks of the Allay goes to your inventory (any block, not only yours).
  - Block drops: `DropPipeline` Route stage (after Fortune / Smelt), same pull as Magnet.
  - Mob drops: the death event drop list. Player deaths are ignored.
  - **Never an item a player threw**: those are never in a block or death drop list, so they are never seen.
- **Several Collectors do not add up:** all copies sit on one Allay, so X = the largest copy (not the sum).
- Who gets the drop: the breaker if the Allay is in range, else the owner of any Allay in range.
- Inventory full: the rest stays on the ground where it fell.
- Nothing to fly: the Allay does not move for it, it holds nothing.
- Small decisions: Epic, 5 Ranks, big numbers (D35: strong and visible). No sound or particle yet (no design ticket).
- Item texture: `allay_collector` item definition, Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

## Allay Miner (D35)

- Rare, pickaxe, Mining. **One ore per trip. Rank = cooldown: 5 / 4 / 3 / 2 / 1 s** (`interval-seconds` 5, `interval-step-seconds` 1, `min-interval-seconds` 1). Config `runes.allay_miner` (`radius` 8, `scan-cap` 3000, `slice-size` 3000: the whole sphere in one beat).
- A `Heartbeat` beat (every 4 ticks) checks the `CooldownService` key `allay_miner` (Recharge applies). If a pickaxe with the Rune is in the hotbar (whatever the player holds), the Allay is free and the cooldown is over:
  - scan a sphere of `radius` (8) around the player (cap `scan-cap`): keep **exposed** (touching air), **natural** ores the pickaxe can harvest;
  - take the nearest; the Allay flies next to it, mines it, comes back. The cooldown starts when it leaves.
- **The pickaxe's effects apply (D37).** The ore breaks as `BreakCause.ALLAY`, so every passive break effect on the pickaxe starts from it (Veinminer, Blast, Ore Sense, Fortune / Smelt…), unless the player sneaks (sneaking mines one block, same as a player's break). Blocks those effects break are `ALLAY_EFFECT`: still the Allay's (inventory drops, no durability, Finds ×0.25), and they start nothing. **Active Runes never fire** (they need a click). **Allay Runes never trigger from an Allay break** (they are timers, not break listeners).
- **Effects that can't run from an Allay break:** none found yet. Click Traits (Fang Line, Ore Pull…) need a click, so they never fire.
- Look: `allay_miner` preset in `EffectPresets` (sparks, crit particles, Allay sound).
- Small decisions: Rare, radius 8, 5 Ranks.
- Item texture: its own `allay_miner` item definition, one model per Rank I to V (gold at V). Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

## Allay Harvester (D35)

- Rare, hoe, Farming. **One mature crop per trip. Rank = cooldown: 5 / 4 / 3 / 2 / 1 s** (same numbers and beat as Allay Miner). Config `runes.allay_harvester` (`radius` 8, `scan-cap` 3000, `slice-size` 3000: the whole sphere in one beat).
- Target: the nearest **mature** age crop (last stage) within `radius` of the player: wheat, carrots, potatoes, beetroots, nether wart, cocoa. **Young crops are never touched.** Berry bushes (right-click Harvest) and Custom Block crops are never taken. Planted or grown, a mature crop counts (the growth rule: `BlockOrigin` decides XP, Fortune, Finds as for a player).
- It breaks the crop as `BreakCause.ALLAY`: **the hoe's effects apply** (area harvest, Fortune, Double Harvest...), sneaking stops them. Full Job XP, Mastery, no durability, drops to your inventory.
- **Replant:** the seed is taken from your inventory **before** the break (never from the harvested drops). Once the crop is gone, `Replanter.plantPaid` puts it back at age 0. Not planted after 40 ticks, or the spot is taken = the seed is refunded. No seed = no replant (the crop is still harvested).
- Look: `allay_harvester` preset in `EffectPresets` (happy particles, compost sparks, plant sound). Holds an iron hoe.
- Small decisions: Rare, radius 8, 5 Ranks (strong, D35: raise if weak).
- Item texture: `allay_harvester` item definition, Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

## Allay Gardener (D35)

- Rare, hoe, Farming. **One young crop grown one stage per trip. Rank = cooldown: 5 / 4 / 3 / 2 / 1 s** (same numbers and beat as Allay Harvester). Config `runes.allay_gardener` (`radius` 8, `scan-cap` 3000, `slice-size` 400: the scan is spread over beats, D43). Works from anywhere in the hotbar (D35). **Fits: hoe.**
- Target: the nearest crop below its last stage within `radius` of the player (wheat, carrots, potatoes, beetroots, nether wart, cocoa). Berry bushes and Custom Block crops are never touched. Needs a hoe with the Rune in the hotbar and an Allay.
- Growth = `BloomModule.grow` (same as Bloom and Verdant Heart): one stage, tagged `grown-bonemeal`. **Harvesting it gives x0.25 XP** (`jobs.bonemeal-multiplier`, D37), never counts for Quests.
- Look: `allay_gardener` preset (happy villager particles on the crop, bone meal and Allay sounds). Holds bone meal.
- Small decisions: Rare, radius 8, 5 Ranks (strong, D35: raise if weak).
- Item texture: `allay_gardener` item definition, Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

## Allay Digger (D35)

- Rare, shovel, Excavation. **One natural shovel block per trip. Rank = cooldown: 5 / 4 / 3 / 2 / 1 s** (same numbers and beat as Allay Miner). Config `runes.allay_digger` (`radius` 8, `scan-cap` 3000, `slice-size` 400).
- **Scan spread over ticks (D43):** 400 blocks per beat (every 4 ticks), loaded chunks only; the trip starts when the sphere is done. Allay Miner still scans in one tick (follow-up).
- Target: the nearest block within `radius` of the player that the shovel mines (`Tag.MINEABLE_SHOVEL`: dirt, grass, sand, gravel, clay, snow...), is **natural** (never placed, grown or fluid-made), touches air, and the shovel can harvest. **Never the block you stand on** (checked at the start and again when the Allay arrives).
- It breaks it as `BreakCause.ALLAY`: **the shovel's effects apply** (area digging, Fortune, Smelt...), sneaking stops them. Full Job XP, Mastery, no durability, drops to your inventory.
- Look: `allay_digger` preset in `EffectPresets` (block crumbs, poof, shovel sound). Holds an iron shovel.
- Small decisions: Rare, radius 8, 5 Ranks (strong, D35: raise if weak). Around the player, not around the last dig (a timer, like Miner).
- Item texture: `allay_digger` item definition, Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

## Allay Guardian (D35)

- Epic, fits the player and every armor piece. Rank 1-5 = **Rank mobs per volley**. Config `runes.allay_guardian`.
- Every `interval-ticks` (30 = 1.5 s, via `Heartbeat`), the Allay zaps the Rank nearest **hostile mobs** within `radius` (10) of **it**, `damage` (12 = 6 hearts) each, as the player. Never players or passive mobs.
- **One volley per copy** (player socket and each armor piece), each with its own Rank: Zap does not add up. Heartbeat phase 10.
- Targets are inside a true sphere of `radius`, not a box.
- It zaps from where it is (no trip). Needs the Allay to exist.
- Look: `allay_guardian` preset in `EffectPresets`: a line of electric sparks and end-rod points from the Allay to each mob, a crackle and a burst on the mob.
- Targets come from `ZapTargets` (`gameplay.zap`): built here because no Zap code existed yet. The Zap Armor Rune (D19) should reuse it.
- Small decisions: Epic, radius 10, damage 12 (doubled from 6 on Alfred's request), 30 ticks, 5 Ranks (strong, D35: raise if weak).
- Item texture: `allay_guardian` item definition, Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

## Allay Prospector (D35)

- Rare, pickaxe, Mining, **3 Ranks = range: radius 8 / 12 / 16** (`radius` 8, `radius-step` 4). Config `runes.allay_prospector`.
- Every `interval-ticks` (60 = 3 s, `Heartbeat` phase 7), while the pickaxe is held and the Allay exists:
  - scan a sphere of the Rank's radius (cap `scan-cap`, 17500; never loads a chunk): natural ores only (placed, grown and fluid-made ores are skipped);
  - outline the nearest `max-ores` (40) **through walls, for you only**, for `seconds` (8) with `OreRevealEvent` (drawn by `BlockReveal`, same aqua outline as Ore Sense). A new scan pushes the end back, so the outlines never blink;
  - the Allay flies to the nearest outlined ore that has air next to it (one trip at a time) and chimes there. It **breaks nothing**.
- **Spread over ticks (D43):** the scan is not done in one tick. Every `slice-ticks` (2) it checks `slice-size` (2000) offsets, about **1000 blocks per tick** (`OreScan.findSlice`). At the end it outlines and sends the Allay. Rank 3 (about 17,000 blocks, 9 slices every 2 ticks) takes about 18 ticks, then waits `interval-ticks` before the next scan.
- Ores sealed in rock are outlined but the Allay cannot reach them: it flies to the nearest one it can.
- Look: `allay_prospector` preset in `EffectPresets` (chime, end-rod sparks, a glint on the ore).
- Small decisions: Rare, 3 Ranks, radius 8 / 12 / 16, 3 s scan, 8 s outline, 40 outlines (D35: strong and visible; raise if weak).
- Item texture: its own `allay_prospector` item definition, Rank I to III. Allay stone + own logo (Allay Rune look, `docs/art-direction.md`).

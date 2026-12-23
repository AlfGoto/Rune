# Mining — design (grilling sessions, 2026-11-10)

Starting values for the Mining Job. Every number lives in config and will be tuned by playtesting. Terms are defined in `../../CONTEXT.md`. All item names are translated (English default + French) through the language files.

## Scope & XP rules
- Mining = natural pickaxe blocks (stone-family blocks, ores, structure blocks). **The block decides the Job, not the tool** (wood broken with a pickaxe gives Woodcutting XP). Shovel blocks belong to Excavation.
- A block only counts when the player breaks it themselves: with a tool, a tool's effect (Veinminer, Blast Mine…), or by hand. TNT and creepers give 0 XP.
- 0 XP: blocks placed by a player, and blocks created by fluids (cobblestone / cobbled deepslate / stone / basalt generators). Exception: obsidian (costs a lava source) always gives its XP.
- **Sneaking mines one block**: while the player sneaks, Veinminer, Tunneler, Starbreaker, Blast Mine and Great Blast break only the mined block (the Blast window stays open). See `design-decisions.md`.
- Multi-block effects (Veinminer, Tunneler, Blast Mine, Great Blast, Starbreaker, Worldheart): full XP and a Cache roll for every block. Veinminer is pickaxe-only and works only on ores (the axe equivalent is Treefeller, see `woodcutting.md`).
- Account Rate: **1.0** — Mining is the reference Job.

## Job XP per block (baseline: stone = 0.2)
Filler blocks follow their hardness, scaled down ×0.2 so filler stays a trickle next to ores:

| Filler block | XP |
|---|---|
| Netherrack | 0.05 |
| Stone, granite/diorite/andesite, tuff… | 0.2 |
| Deepslate | 0.3 |
| End stone | 0.4 |

Fixed values:

| Block | XP |
|---|---|
| Coal ore | 4 |
| Copper ore | 4 |
| Nether gold ore | 4 |
| Nether quartz ore | 5 |
| Amethyst cluster | 5 |
| Copper blocks (Trial Chambers, all variants) | 6 |
| Obsidian (natural or fluid-made) | 6 |
| Iron ore | 8 |
| Redstone / Lapis ore | 8 |
| Gold ore | 12 |
| Gilded blackstone | 15 |
| Raw iron / copper / gold block | 20 |
| Diamond ore | 30 |
| Emerald ore | 40 |
| Ancient debris | 60 |
| Gold block (Bastions, ruined portals) | 100 |

Deepslate ore variants: ×1.25. Structure blocks need no structure detection: a placed one gives 0 XP anyway.

## Level curve (shared by all Jobs)
XP from level L to L+1 = `50 × L^1.3`.

| Level | Total XP | ~Time at 2,500 XP/h |
|---|---|---|
| 5 | ~690 | 17 min |
| 10 | ~3,850 | 1.5 h |
| 15 | ~10,200 | 4 h |
| 20 | ~20,000 | 8 h |
| 25 | ~34,000 | 14 h |

Job Levels give recipes and milestone Rune Caches — never passive stats.

**Milestone Caches** (may be raised later): one at every level (D40). Levels that are not on the table give a Common Cache. Table levels (every 5th): Lvl 5 Common, 10 Uncommon, 15 Rare, 20 Rare, 25 Epic, 30 Epic, then Epic every 5 levels with a Legendary Cache every 25 levels (50, 75, 100…).

## Tungsten ore (ADR 0006, D14)
A Custom ore (a note block on note 20 with its own texture). It drops raw tungsten. It generates in new chunks (D14 part 2).
- **World generation:** deepslate only, **Y −64 to −41** (below −40, never above), 2–4 blocks per vein, **0.04 veins per chunk (about 1 per 25 chunks)**. New chunks only. Numbers in `custom-blocks.tungsten_ore`. Also `/rune give tungsten_ore`.
- 80 XP if natural. Hardness 10: mined with an **iron pickaxe or better**; anything else is slow and drops nothing.
- Drops **raw tungsten** (1.1, D14 part 1), not itself. The ore item (Epic, `/rune give tungsten_ore`) still places it: a `placed` block, no XP.
- Ore sonars see it. Explosions do not break it.
- Sounds like a note block (wood): see ADR 0006, known limits.
- Numbers in `custom-blocks.tungsten_ore` (config).
- **The chain** (D14). All are paper-based Rune items, so none can be placed:
  - **Raw tungsten** (Uncommon): a normal Mining drop, not a Find roll. Fortune follows `BlockOrigin.mayMultiply()` like any ore. The Smelt Rune does not turn it into an ingot (it works on vanilla materials).
  - **Tungsten ingot** (Rare): smelt raw tungsten in a furnace (10 s) or blast furnace (5 s), 0.7 XP. Numbers in `custom-blocks.tungsten_smelting`. Recipes take an exact raw tungsten stack, so plain paper never smelts.
  - **Tungsten block** (Epic): 9 ingots in a 3×3 grid; 1 block → 9 ingots. Both recipes are unlocked at Mining level 1. **It shows as a 3D cube** (item model with `minecraft:block/cube_all`) in the inventory, hand and on the ground, but **it cannot be placed** (paper base, no Custom Block slot used).
  - Textures: vanilla raw iron / iron ingot / iron block in the tungsten steel-blue ramp (`tools/texture-gen/v3/items.py`).

## Rune Caches from mining
- Drop chance per block = `XP × 0.05%` (stone ≈ 1/10,000, diamond 1.5%, emerald 2%).
- Contents: 60% Mining Runes, 40% general passive Runes (Player/Armor Runes).
- Rarity of the dropped Cache: Common (decided 2026-11-22, config `caches.drop-rarity`). Same loot table; Rarity shifts odds and quantity.
- No Cache drops in Creative (decided 2026-11-22). Milestone Caches still work.

## Pickaxe base stats
Default by Harvest Tier, overridable per pickaxe:

| | Speed | Durability |
|---|---|---|
| stone-tier | 4 | 131 |
| iron-tier | 6 | 250 |
| diamond-tier (Rare) | 8 | 1,561 |
| Epic / Legendary | 12 (gold speed) | 2,031 (netherite) |

Relics may exceed these.

## Mastery
+1 Capacity every **500 valuable Job Actions** (for pickaxes: ores mined), up to +75% of base Capacity. Each Job sets its own value when it is designed (axes: 1,000 logs). Rune Armor has no Mastery.

## Pickaxes
Players start with nothing and craft the vanilla wooden pickaxe (no Capacity). First Rune pickaxes unlock at Mining Level 2.

### Upgrade lines
```
UNBREAKING      Flint (C) ─► Ironbound (U) ─► Obsidian (E) ─► Briseroc (L)
SPEED       Coal (C) ─► Copper (U) ─► Redstone (R) ─► Tunneler (E)
DETECTION   Bone (U)
LOOT        Magnetite (U) ─► Geode (R) ─► Ender (E)
RELICS      Warden Pickaxe (L), Starbreaker (L)
FUSED       Warden Pickaxe + Starbreaker ─► Worldheart (L)
```
**Removed in 1.1 (D1):** the biome pickaxes (Lichen, Fiery, Emerald, Prismarine, Echo) and the Worldpick. Detection now ends at Bone.

### List
| Lvl | Pickaxe | Rarity | Tier | Capacity | Trait |
|---|---|---|---|---|---|
| 2 | Flint | Common | stone | 3 | Fortune · mines slower |
| 2 | Coal | Common | stone | 3 −1 | Mines faster · lower durability |
| 4 | Copper | Uncommon | stone | 6 | Faster as it oxidizes; wax to lock the stage |
| 5 | Ironbound | Uncommon | iron | 6 +2 | Plain, very durable |
| 7 | Bone | Uncommon | iron | 6 | Chance that breaking stone reveals nearby ores |
| 8 | Magnetite | Uncommon | iron | 6 | Magnet (drops pulled to inventory) |
| 11 | Redstone | Rare | diamond | 10 −2 | Momentum: faster per block in a row, resets after 2 s |
| 12 | Geode | Rare | diamond | 10 | Chance for bonus gems |
| 18 | Obsidian | Epic | diamond | 14 +3 | Nearly unbreakable · slow |
| 20 | Tunneler | Epic | diamond | 14 −3 | Mines 3×3 · slower, more durability use |
| 22 | Ender | Epic | diamond | 14 | Drops go to Ender Chest |
| Blueprint (chests and Quests) | Briseroc | Legendary | diamond | 18 | Keeps Unbreaking 95% (no slowness); 40% chance to triple ores; mines 20% faster; self-repairs in total darkness |
| Relic | Warden Pickaxe | Legendary | diamond | 18 | Pings a sonar by itself (no block to break) revealing all ores within 16 blocks |
| Relic | Starbreaker (FR: Fendeur d'étoiles) | Legendary | diamond | 18 | Mines 5×5 with no speed loss |
| Fused Relic | Worldheart (FR: Cœur du Monde) | Legendary | diamond | 18 | Mines 5×5 with no speed loss; every ore broken pings a 24-block sonar; right-click: pulls every revealed ore within 16 blocks straight into the inventory |

- Unbreaking and Speed lines built (#73, 2026-11-26; Copper and Redstone already existed). Small decisions by Claude, starting values in config `traits.flint_pickaxe`, `traits.coal_pickaxe`, `traits.ironbound_pickaxe`: Flint = Fortune 15% + 10% slower; Coal = 15% faster, durability 100; Ironbound = Capacity +2, durability 500 (Mining 5, recipe consumes the Flint Pickaxe so Runes carry over; grid `III / HP`). Names: Ironbound Pickaxe / Pioche cerclée de fer. Fortune and Efficiency are the existing effects, so Runes stack.
- Loot line built (#75, 2026-11-28). Small decisions by Claude, starting values in config `traits.magnetite_pickaxe.radius` and `traits.geode_pickaxe.bonus_gem_percent`, can be tuned later:
  - **Magnetite** (Mining 8) = Trait `magnet` with radius 4 (a Magnet Rune at Rank 2), so it stacks with Magnet Runes. Names: Magnetite Pickaxe / Pioche en magnétite. Grid `RCR / _R_ / _H_` (R raw iron block, C compass, H Reinforced Handle).
  - **Geode** (Mining 12, consumes the Magnetite Pickaxe) = Trait `bonus_gems`: 15% chance of +1 gem (`gameplay.drops.BonusGemsListener`). Gems = diamond, emerald, lapis lazuli, quartz, amethyst shard. One roll per block, on the first gem stack, above 100% gives several. No bonus on blocks a player placed, or on Silk Touch drops (they are not gems). Geode does not keep Magnet (the docs give it only the gems Trait). Names: Geode Pickaxe / Pioche de géode. Grid `AAA / DPG` (A amethyst block, D diamond, P Magnetite Pickaxe, G Gem Setting).
  - **Ender** (Mining 22, consumes the Geode Pickaxe) = Trait `ender_drops`: the block's drops go to the Ender Chest (`MagnetListener`), before Magnet. What does not fit stays on the ground (or is pulled to the inventory if a Magnet is installed). Only the block's own drops, not the items lying nearby. Names: Ender Pickaxe / Pioche de l'Ender. Grid `ESE / BPB / _C_` (E eye of ender, S shulker shell, B diamond block, P Geode Pickaxe, C Ender Chest).
- Obsidian and Tunneler built (#77, 2026-11-28). Small decisions by Claude, starting values in config `traits.obsidian_pickaxe`, `traits.tunneler`: **Obsidian** = Unbreaking 95% (`unbreaking` Trait binding: 95% of durability use is spared; installed Unbreaking Runes stack, Rank 1 already reaches 100%) + 20% slower, Capacity +3, Harvest Tier diamond (speed and durability come from Epic: `tools.epic-speed`, `tools.epic-durability`). **Tunneler** = `tunneler` Trait flag + 20% slower, Capacity -3. Tunneler breaks the 3×3 square around the block, facing the side the player mined (`gameplay.veins.TunnelScan`; the side comes from the click, or the look direction if unseen), only pickaxe-mineable blocks, never bedrock, through `BlockBreaker`: every block gives full XP and a Cache roll and **wears the tool** (that is the "more durability use": up to 9 blocks per swing; Unbreaking applies per block). Names: Obsidian Pickaxe / Pioche d'obsidienne, Tunneler / Tunnelier. Recipes: Obsidian (Mining 18) grid `DPD` / `GIP` (D diamond block, P Abyssal Plate, G ghast tear, I Ironbound Pickaxe); Tunneler (Mining 20) grid `DKD` / `SRK` (D diamond block, K Deep Core, S sticky piston, R Redstone Pickaxe). Both consume the previous pickaxe, so Runes carry over.
- Briseroc built (#78, 2026-11-28). Small decisions by Claude, starting values, can be tuned later (the Worldpick of the same ticket was removed in 1.1, D1):
  - **Briseroc** (Alfred's decision, it must not be weaker than the Obsidian Pickaxe it consumes) = four Traits (config `traits.briseroc`): `unbreaking` **95%** (same binding and value as Obsidian, `traits.obsidian_pickaxe.unbreaking_percent`, but **not** its 20% slowness); `triple_ores` **40% chance that all drops of an ore are tripled** (`gameplay.drops.TripleOresListener`; one roll per block, ores a player placed are left alone, stacks with Fortune, runs before Magnet; above 100% always triples, never more than x3); `efficiency` **+20% mining speed**, always on (`traits.briseroc.speed`); and `darkness_repair` (`gameplay.durability.DarknessRepair`): **2 durability points per second** while held in the main hand in total darkness (light level 0 at the eyes, sky light included, so deep caves or sealed rooms, not the surface at night). A Broken Briseroc is repaired too. Capacity 18. Recipe is the Blueprint one (Obsidian Pickaxe consumed); grid `NHN / BCB / _O_` (N netherite block, H heart of the sea, B beacon, C Legendary Core, O Obsidian Pickaxe).
- Briseroc Blueprint: **abandoned mineshaft chests 2%, Legendary Mining Quests 3%** (Job Level 20+, `structure-loot`). Registered in `CoreBlueprintsModule`.
- Mining Relics built (#79, 2026-11-28). Small decisions by Claude, starting values in config `traits.warden_pickaxe` and `structure-loot`, can be tuned later. Both are Legendary, diamond tier, Capacity 18, no recipe. Names: Warden Pickaxe / Pioche du Gardien, Starbreaker / Fendeur d'étoiles.
  - The Warden Pickaxe Trait text says "16 blocks" in the lang files (hardcoded). If `traits.warden_pickaxe.radius` changes, change the text too.
  - **Warden Pickaxe** = Trait `warden_sonar` (value = radius, 16, the most the sonar allows; `gameplay.detection.SonarPing`). Changed 2026-11-28 at Alfred's request: no block to break any more. It **pings by itself** every `interval-seconds` (10) while held in the main hand, and outlines every ore within the radius around the player (Block Reveal, aqua) for `seconds` (8). It stacks with Ore Sense (they only add outlines). Config: `traits.warden_pickaxe.radius`, `.interval-seconds`, `.seconds`. The "16 blocks" in the lang text is hardcoded: change it with the radius.
  - **Starbreaker** = Trait `starbreaker` flag: the Tunneler's tunnel, 5×5 instead of 3×3 (`TunnelerListener`, `TunnelScan.square` with a radius): up to 24 extra blocks, facing the side mined. Mining forward (a side face), the 5×5 is centered on the **block above** the mined one, so the player does not have to aim at the upper row; mining up or down it stays centered (changed 2026-11-28 at Alfred's request; the Tunneler stays centered). Only pickaxe blocks, never bedrock, each through `BlockBreaker` (full XP, Cache roll, durability per block). **No speed loss**: no `efficiency` malus, unlike the Tunneler.
  - **Where they are found** (all through `structure-loot`, with the Mining Level 25 gate): Warden Pickaxe in Ancient City chests (1%); Starbreaker in Trial Chambers vaults (0.5% normal vault, 1.5% ominous vault; `VaultLootListener`, on `BlockDispenseLootEvent`, key = the vault's loot table); both from **Legendary-tier Mining Quests** (2% each, table `rune:quests/mining`, rolled by `QuestTracker` when the Quest ends). Pickaxe Relics never come from other Jobs' Quests. Test: `/rune give warden_pickaxe`, `/rune give starbreaker`, `/rune debug loot-chest chests/ancient_city`.
- Relics: Ancient City chests (Warden Pickaxe), Trial Vault chests (Starbreaker), and ultra-rare Legendary-tier Mining Quest rewards; only for players at Mining Level 25+.
- Worldheart: no Blueprint; recipe = Warden Pickaxe + Starbreaker + 2 Legendary Cores + 4 netherite blocks + 2 beacons + 1 heavy core + 16 echo shards. Ores pulled by its click give full XP and a Cache roll each.
- Worldheart built (#80, 2026-11-29). Small decisions by Claude, starting values in config `traits.worldheart`, can be tuned later:
  - **Recipe that is built** (Mining 25, the Relic level; both Relics consumed so Runes carry over): grid `NWN / CHC / BSB` = W Warden Pickaxe, S Starbreaker, C Legendary Core (x2), N netherite block (x2), B beacon (x2), H heavy core. **The 3×3 grid has 9 cells**, so 2 of the 4 netherite blocks and the 16 echo shards are left out (the 2 Legendary Cores already hold 4 echo shards). The table above keeps the full wish list.
  - **Trait**: three bindings. `starbreaker` (the 5×5 with no speed loss, `TunnelerListener`); `ore_ping` = 24: each ore the player mines **with their own break** (not the 5×5's or the pull's, so it never chains) outlines every ore within 24 blocks of it for 8 s (`gameplay.detection.OrePing`, fires `OreRevealEvent`, outline aqua); `ore_pull` = 16 (`gameplay.detection.OrePull`).
  - **Ping cap**: the ping outlines at most **64 ores** (nearest to the broken ore first, `max-ores`, same key as the pull): each outline is one entity spawned on the main thread. Ore Sense and `/rune debug reveal` fire `OreRevealEvent` too (drawn by `OreRevealListener`), so the pull sees their ores.
  - **Pull**: right-click, in air or on a block. It takes every ore the player currently sees outlined (from any reveal source: Ore Sense, the Warden's sonar, Worldheart; `RevealedOres` remembers them until their outline ends) within 16 blocks, nearest first, **at most 64 per click** (`max-ores`: a click breaks them all in one tick, which can lag; the rest stay outlined). Each is broken as the player (`BlockBreaker`): **full Job XP, a Cache roll, Fortune/Smelt/Triple Ores and tool wear per ore**. The drops go into the inventory (what does not fit stays on the ground). **Cooldown 5 s** (`cooldown-seconds`); with no outlined ore in range the action bar says so and there is no cooldown.
  - Names: Worldheart / Cœur du Monde. Test: `/rune give worldheart`.

## Components (shared with every Job)
Every Component is a Mining recipe. **Unlock Mining Level (decided by Alfred, 2026-12-19):** the four common ones at Level 2 (the first level a Job page shows), the rarer ones later but never above the lowest recipe that uses them, so the Job page shows how to craft each one before it is needed.

| Component | Mining Level | Recipe | Used by |
|---|---|---|---|
| Reinforced Handle | 2 | 2 sticks + 1 iron ingot + 1 leather | Every Uncommon+ tool and weapon |
| Reinforced Lining | 2 | 2 leather + 1 wool + 1 iron ingot | Every Uncommon+ armor piece |
| Gem Setting | 2 | 1 gold ingot + 4 gold nuggets | Rare tools and armor |
| Echo Lens | 2 | 4 echo shards + 1 amethyst shard + 1 tinted glass | Detection effects (scoped bow…) |
| Deep Core | 16 (first use: Tunneler, 20) | 4 deepslate + 4 amethyst shards + 1 diamond | Epic Mining gear and armor, Alchemy |
| Abyssal Plate | 12 (first use: Obsidian Pickaxe, 18) | 4 obsidian + 4 crying obsidian + 1 netherite scrap | Epic tools and armor of every Job |
| Legendary Core | 20 (first use: the craftable Legendaries) | 1 nether star + 1 dragon head + 1 netherite ingot + 4 diamond blocks + 2 echo shards | Every craftable Legendary, every Job |

## Pickaxe recipes
| Pickaxe | Recipe |
|---|---|
| Flint | 3 flint + 2 sticks |
| Coal | 2 coal + 1 cobblestone + 2 sticks |
| Copper | Coal Pickaxe + 3 copper ingots + Reinforced Handle |
| Ironbound | Flint Pickaxe + 3 iron ingots + Reinforced Handle |
| Bone | 3 bone blocks + 1 skeleton skull + Reinforced Handle |
| Magnetite | 3 raw iron blocks + 1 compass + Reinforced Handle |
| Redstone | Copper Pickaxe + 2 redstone blocks + 1 diamond + Gem Setting |
| Geode | Magnetite Pickaxe + 3 amethyst blocks + 1 diamond + Gem Setting |
| Obsidian | Ironbound Pickaxe + 2 Abyssal Plates + 2 tungsten blocks + 1 ghast tear |
| Tunneler | Redstone Pickaxe + 2 Deep Cores + 1 sticky piston + 2 tungsten blocks |
| Ender | Geode Pickaxe + 1 Ender Chest + 1 shulker shell + 2 eyes of ender + 2 tungsten blocks |
| Briseroc | Obsidian Pickaxe + Legendary Core + 2 beacons + 2 netherite blocks + 1 heart of the sea (Blueprint required) |
| Worldheart | Warden Pickaxe + Starbreaker + 2 Legendary Cores + 4 netherite blocks + 2 beacons + 1 heavy core + 16 echo shards |

Obsidian, Tunneler and Ender use tungsten blocks (Epic) in place of diamond blocks (1.1, D15). The others are unchanged.

## Biome pickaxes: removed in 1.1 (D1)

Lichen, Fiery, Emerald, Prismarine, Echo and the Worldpick are deleted, with their Traits (`glow`, `no_air_penalty`, `echo_ping`, move speed) and config. **Kept:** the Places Mountains, Ocean, Nether and Lush Caves (Place Quests use them), the Echo Lens Component, and `no_water_penalty` (used by kept items). The Affinity Trait ids that biome tools used were deleted with the Affinity Runes (1.1, D3). Gem Setting stays (Redstone and Geode use it). The kept Places: **Mountains** (meadow, grove, snowy_slopes, jagged_peaks, frozen_peaks, stony_peaks, windswept_hills, windswept_gravelly_hills), **Ocean** (every `*_ocean` biome) and **Nether** (the 5 Nether biomes).

## Mining Runes
Generic effects fit pickaxe, axe and shovel; cave/ore effects are pickaxe-only.

| Rune | Rarity | Max Rank | Per Rank | Fits |
|---|---|---|---|---|
| Efficiency | Common | 5 | +8% mining speed | pickaxe, axe, shovel |
| Unbreaking | Uncommon | 4 | −25% durability use | every tool, weapon, fishing rod and armor piece |
| Fortune | Uncommon | 3 | +15% chance of +1 drop | pickaxe, axe, shovel |
| Magnet | Uncommon | 3 | Pull radius +2 blocks | pickaxe, axe, shovel, hoe, every weapon |
| Ore Sense | Uncommon | 3 | +5% chance to outline nearby ores | pickaxe |
| Deepstride | Uncommon | none | Mine faster (+20% mining speed) below Y 0, +16 Y per Rank | pickaxe |
| Smelt | Rare | 3 | +25% smelt chance | pickaxe, axe, shovel, hoe, every weapon |
| Cache Hunter | Rare | 3 | +15% Rune Cache chance | pickaxe, axe, shovel, hoe, every weapon |
| Ore Dash *(Active)* | Rare | 3 | Dash to the ore you look at, range 8/12/16, cooldown 10 s | pickaxe |
| Boomerang *(Active)* | Epic | none | Throws the tool 5 / 6 / 8 / 10 blocks, then +2 per Rank; breaks the first natural block it can harvest, no cooldown | axe, pickaxe, shovel |
| Blast Mine *(Active)* | Epic | 3 | For 3 s every block you mine explodes 3×3, cooldown 30 → 10 s | pickaxe |
| Ore Bloom | Epic | 5 | Mining an ore: +8% chance a neighbouring stone becomes that ore | pickaxe |
| Silk Touch | Epic | 1 | Blocks drop themselves; disables Fortune, Smelt, Ore Bloom | pickaxe, axe, shovel |
| Great Blast *(Active)* | Legendary | 3 | For 3 s every block you mine explodes 3×3×3, cooldown 60 → 20 s | pickaxe |
| Veinminer | Legendary | 3 | Mines a vein of ores: 8 / 16 / 32 blocks | pickaxe |

- Speed Runes (Efficiency, Deepstride; `gameplay.runes.SpeedBonuses`, `content.runes.SpeedRunesModule`). The speed of all installed Runes that apply is summed (Stacking), then applied to the player's block break speed (× 1 + total/100) when a block starts to break, so it follows the tool in hand, the block and the Place. Per-Rank values and Max Ranks are in config (`runes.speed.*`). The Affinity Runes (D3) and the Specialist Runes (D4) were removed in 1.1.
- Ore Bloom: bloomed ores give full XP and can bloom again. Does not work with Silk Touch.
- **Rune descriptions** (#269, small decisions by Claude, can be tuned later): every Mining and Woodcutting Rune has a `.desc` template in `lang/<language>/rune_descriptions.json` (Efficiency, Fortune and Smelt were already in `speed_runes.json` and `items.json`). Extra values: Deepstride `{speed}`, Ore Sense `{radius}` and `{seconds}`, Blast Mine and Great Blast `{seconds}`. Texts are kept short (2 lines at most, about 55 characters). Test: `RuneDescriptionCoverageTest` (tagged `everything-enabled`, runs in its own `testEverythingEnabled` task after `test`, because enabling every module leaves MockBukkit state behind). It fails for a non-test Rune with no description in EN or FR, an unprovided placeholder, or a text over 2 lines (measured with the real `{target}`).
- Unbreaking, Magnet, Cache Hunter (built in #67; small decisions made by Claude, starting values in config `runes.unbreaking`, `runes.magnet`, `runes.cache_hunter`, can be tuned later). Names: Unbreaking / Solidité, Rune of Magnetism / Magnétisme, Rune of Cache Hunting / Chasse aux Caches.
  - **Unbreaking** (`gameplay.durability`): each point of durability damage is spared with the chance of the Rune (25% per Rank, like vanilla Unbreaking), so on average the tool loses 25% less per Rank. Stacking is capped at 100%: **Rank 4 makes the tool lose no durability.** Rune Tools and Rune Armor (1.1, D18). A negative Unbreaking (Tempest Axe, −50%) is summed with the Ranks first, then the 100% cap applies: Rank 4 + Tempest = 50% spared.
  - **Magnet** (`gameplay.drops.MagnetListener`): the radius is 2 blocks per Rank (2 / 4 / 6), around the first block of the use (the sweep runs once per player per area use, not once per block: audit 1.1 F3). The block's own drops (after Fortune and Smelt) go straight into the inventory, and so do the dropped items lying within the radius (Rune Caches, and the drops of a Veinminer or Tunneler break once those are built). Items a player threw are left alone. What does not fit in the inventory stays on the ground. Silk Touch drops are spawned before the pull, so they are not caught (a known gap).
    - Known gap, accepted: Magnet does not pull drops made by `breakNaturally()`: the extra logs of a Felled Tree (`FelledTreeTraitListener`) and leaves (`LeafListener`).
  - **Cache Hunter** (`gameplay.caches.CacheDropListener`): +15% per Rank is **relative** to the Cache chance (XP × 0.05%): diamond ore 1.5% becomes 1.725% at Rank 1 and 2.175% at Rank 3. An absolute +15% would turn stone into a Cache machine. It reads the tool of the Job Action, so it follows the tool in hand. Stacks with a Trait that uses `cache_hunter`.
- Ore Runes (decided by Alfred, built in #68; numbers in config under `runes.deepstride`, `runes.ore_sense`, `runes.ore_bloom`, all starting values):
  - **Stone family** (`gameplay.runes.StoneFamily`): stone, deepslate, granite, diorite, andesite, tuff, netherrack.
  - **Deepstride**: the Rune's value is the depth line. Rank 1 works below Y 0, each Rank moves the line up 16. Below the line the player gets +20% mining speed (through `SpeedBonuses.registerByValue`, so each installed Deepstride adds its 20% when the player is under its own line). Pickaxe only. Not built: move speed (the docs say "move faster", Alfred decided mining speed).
  - **Ore Sense**: each stone-family block broken rolls the chance (5% per Rank). On success, every ore in a cube of 8 blocks each way around the broken block (17×17×17) is outlined with Block Reveal (aqua) for 5 s. Effect id `ore_sense`; the Bone Pickaxe Trait will reuse it. It lives in `visuals.reveal` (it only shows things), so Content and Gameplay never depend on Visuals.
  - **Ore Bloom**: each ore mined rolls the chance (8% per Rank, stacking above 100% gives several blooms). One random neighbour among the 6 faces that is stone-family becomes the same ore: deepslate variant for deepslate, Nether ore for netherrack. An ore has no variant in the wrong stone (iron never grows in netherrack, Nether gold never in stone, ancient debris never blooms). Neighbours that Block Tracking remembers (placed, fluid, grown) are skipped so placed stone cannot be farmed. A bloomed ore is not tagged, so it gives full XP and can bloom again. A small particle burst shows the bloom. Silk Touch turns it off (`Stacking`).
  - Runes use the `test_rune` model until Rune art exists.
- **Veinminer** (built in #69; numbers in config under `runes.veinminer`, starting values: base 8, ratio 2, max-rank 3; the value does not grow by a fixed step, it doubles per Rank, so `RankValues.multiplied`). Legendary, pickaxe only. When the player mines a natural ore with a tool, every ore of the same kind that touches it (sides, edges and corners; deepslate and plain ore of one kind count as the same) is mined too, nearest first, up to the cap: 8 / 16 / 32 blocks **including the first one**. Ores that Block Tracking remembers (placed, grown, fluid) are left alone and cut the vein. Stone and other ores are not part of the vein. It is always on (no sneak toggle). Silk Touch does not turn it off. The tool pays durability for every block and Fortune, Smelt and drops apply per block.
  - **Shared multi-block break** (`gameplay.veins.BlockBreaker` + `VeinScan`): breaks each block as the player (`Player#breakBlock` inside `Triggers.asEffect`), so every block fires the normal break events: full Job XP, Cache roll, drops, Quests, Mastery. The breaks have cause `EFFECT`, and only a `TOOL` break starts a vein, so effects never chain. Tunneler, Blast Mine, Treefeller and the others should reuse it. The loop stops when the held item is no longer a Rune item, or when it is Broken (same check as Woodcutting).
  - Runes use the `veinminer` model (art-direction: diamond vein).
- **Ore Dash, Blast Mine, Great Blast** (built in #70, 2026-11-28; Active Runes, pickaxe only, numbers in config under `runes.ore_dash`, `runes.blast_mine`, `runes.great_blast`; small decisions by Claude, starting values, can be tuned later; `content.runes.ActiveMiningRunesModule`, `BlastListener`, `gameplay.blast`, `gameplay.detection.VisibleOre`). Names: Rune of Ore Dash / Rune de Bond minier, Rune of Blast Mine / Rune d'Explosion minière, Rune of Great Blast / Rune de Grande Explosion. Real textures, Rank layered models.
  - **Ore Dash** (Rare, Max Rank 3): value = range 8 / 12 / 16 blocks. **Rule (decided by Alfred, 2026-11-28): the dash Runes (Ore Dash, Tree Dash) dash into the block you are looking at**, not the nearest one. The click pushes the player to the **ore they look at** within range (any ore, deepslate and Nether included, and ancient debris): one ray trace, no scan. Not looking at an ore in range: the action bar says so and **there is no cooldown**. Made stronger and usable sooner after the first test (starting values, can be tuned): cooldown **10 s** (was 20) at every Rank, push `speed-per-block` 0.3, `max-speed` 3.0, `lift` 0.5 (Tree Dash keeps 0.2 / 2.5 / 0.4).
  - **Blast Mine** (Epic, Max Rank 3): changed by Alfred's request (2026-11-28, "3×3 per 30 s is too weak"): the click opens a **3-second window** (`armed-seconds`). During the window **every pickaxe block** the player mines with that tool also breaks the 8 blocks around it in a **3×3 square flat to the face they mine** (the face their look hits). Cooldown 30 / 20 / 10 s, starting at the click.
  - **Great Blast** (Legendary, Max Rank 3): same 3-second window, but the **26 blocks of the 3×3×3 cube** around each mined block. Cooldown 60 / 40 / 20 s. If both windows are open, Great Blast goes off and Blast Mine waits.
  - Common rules: the window ends after `armed-seconds` (3) or when the player leaves. A block that is not a pickaxe block (dirt, wood) or a tool without the Rune does not blast, and costs nothing. The blast takes only **breakable pickaxe blocks** (`Tag.MINEABLE_PICKAXE`, not air, not bedrock): stone, ores, but not dirt or logs. Each block goes through the shared multi-block break (`BlockBreaker`): full XP, Cache roll, drops, Fortune/Smelt and durability per block. Blocks broken by a blast never start another blast or a Veinminer. Blocks that Block Tracking remembers are broken too (they give 0 XP anyway).
- Silk-touched ore gives normal XP when first broken; once placed it gives 0.

## Mining armor: removed in 1.1 (D6)
The 20 pieces (Miner's, Caver's, Driller's, Abyssal, and the 4 Legendary pieces with their Blueprints) and depth scaling are deleted. New armor comes as the rarity lines of D7 and D8 (`docs/history/rework-1.1.md`). The generic Rune Armor framework stays.

## Mining Quests
Quest Types at launch: Collect ("mine 20 iron"), Place ("mine 50 blocks in a Mineshaft"), Depth ("mine 10 ores below Y −32"), Tool ("mine 100 blocks with a Coal Pickaxe"). Each is drawn at a Quest Tier (see `design-decisions.md`). Later: Challenge ("without placing torches", timed). Legendary-tier Mining Quests can, ultra-rarely, reward pickaxe Relics; Legendary-tier Quests can reward the Roots of the World Blueprint.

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

Job Levels give recipes, Blueprints and milestone Rune Caches — never passive stats.

**Milestone Caches** (may be raised later): one every 5 levels — Lvl 5 Common, 10 Uncommon, 15 Rare, 20 Rare, 25 Epic, 30 Epic, then Epic every 5 levels with a Legendary Cache every 25 levels (50, 75, 100…).

## Tungsten ore (2026-12-05, Alfred, ADR 0006)
A Custom ore (a note block on note 20 with its own texture).
- **80 XP** (ancient debris 60). Hardness 10: mined with an **iron pickaxe or better**; anything else is slow and drops nothing.
- Drops itself (Epic item), like ancient debris. Placing it gives a `placed` block: no XP.
- Ore sonars see it. Explosions do not break it.
- Generates in new chunks only: Overworld Y −64 to −58 (deepslate, tuff), 8% of chunks, 1–3 blocks; Nether Y 8 to 22 (netherrack, basalt, blackstone), 10% of chunks, 1–2 blocks, rarer than ancient debris.
- Numbers in `custom-blocks.tungsten_ore` (config). No use in recipes yet.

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
STURDY      Flint (C) ─► Ironbound (U) ─► Obsidian (E) ─► Briseroc (L)
SPEED       Coal (C) ─► Copper (U) ─► Redstone (R) ─► Tunneler (E)
DETECTION   Bone (U) ─► Echo (R)
LOOT        Magnetite (U) ─► Geode (R) ─► Ender (E)
BIOMES      Lichen (U) + Prismarine (R) + Emerald (R) + Fiery (R) + Echo (R) ─► Worldpick (L)
RELICS      Warden Pickaxe (L), Starbreaker (L)
FUSED       Warden Pickaxe + Starbreaker ─► Worldheart (L)
```
Echo serves both Detection and Biomes; sacrificing it for the Worldpick means crafting another one.

### List
| Lvl | Pickaxe | Rarity | Tier | Capacity | Trait |
|---|---|---|---|---|---|
| 2 | Flint | Common | stone | 3 | Fortune · mines slower |
| 2 | Coal | Common | stone | 3 −1 | Mines faster · lower durability |
| 4 | Copper | Uncommon | stone | 6 | Faster as it oxidizes; wax to lock the stage |
| 5 | Ironbound | Uncommon | iron | 6 +2 | Plain, very durable |
| 6 | Lichen | Uncommon | stone (−1) | 6 +1 | Affinity: Lush Caves; glows (light around you) |
| 7 | Bone | Uncommon | iron | 6 | Chance that breaking stone reveals nearby ores |
| 8 | Magnetite | Uncommon | iron | 6 | Magnet (drops pulled to inventory) |
| 10 | Fiery | Rare | diamond | 10 | Affinity: Nether; Smelt chance |
| 11 | Redstone | Rare | diamond | 10 −2 | Momentum: faster per block in a row, resets after 2 s |
| 12 | Geode | Rare | diamond | 10 | Chance for bonus gems |
| 13 | Emerald | Rare | diamond | 10 | Affinity: Mountains (mining + move speed) |
| 14 | Prismarine | Rare | diamond | 10 | Affinity: Ocean; full speed underwater / floating |
| 15 | Echo | Rare | iron (−1) | 10 +2 | Affinity: Deep Dark; sonar ping outlines ores through walls |
| 18 | Obsidian | Epic | diamond | 14 +3 | Nearly unbreakable · slow |
| 20 | Tunneler | Epic | diamond | 14 −3 | Mines 3×3 · slower, more durability use |
| 22 | Ender | Epic | diamond | 14 | Drops go to Ender Chest |
| — | Worldpick (FR: Pioche du Monde) | Legendary | diamond | 18 | Affinity everywhere, Smelt, Glow, Echo ping, no water/air penalty, move speed (all always on) |
| 22 (Blueprint) | Briseroc | Legendary | diamond | 18 | Keeps Sturdy 95% (no slowness); 40% chance to triple ores; mines 20% faster; self-repairs in total darkness |
| Relic | Warden Pickaxe | Legendary | diamond | 18 | Pings a sonar by itself (no block to break) revealing all ores within 16 blocks |
| Relic | Starbreaker (FR: Fendeur d'étoiles) | Legendary | diamond | 18 | Mines 5×5 with no speed loss |
| Fused Relic | Worldheart (FR: Cœur du Monde) | Legendary | diamond | 18 | Mines 5×5 with no speed loss; every ore broken pings a 24-block sonar; right-click: pulls every revealed ore within 16 blocks straight into the inventory |

- Sturdy and Speed lines built (#73, 2026-11-26; Copper and Redstone already existed). Small decisions by Claude, starting values in config `traits.flint_pickaxe`, `traits.coal_pickaxe`, `traits.ironbound_pickaxe`: Flint = Fortune 15% + 10% slower; Coal = 15% faster, durability 100; Ironbound = Capacity +2, durability 500 (Mining 5, recipe consumes the Flint Pickaxe so Runes carry over; grid `III / HP`). Names: Ironbound Pickaxe / Pioche cerclée de fer. Fortune and Haste are the existing effects, so Runes stack.
- Loot line built (#75, 2026-11-28). Small decisions by Claude, starting values in config `traits.magnetite_pickaxe.radius` and `traits.geode_pickaxe.bonus_gem_percent`, can be tuned later:
  - **Magnetite** (Mining 8) = Trait `magnet` with radius 4 (a Magnet Rune at Rank 2), so it stacks with Magnet Runes. Names: Magnetite Pickaxe / Pioche en magnétite. Grid `RCR / _R_ / _H_` (R raw iron block, C compass, H Reinforced Handle).
  - **Geode** (Mining 12, consumes the Magnetite Pickaxe) = Trait `bonus_gems`: 15% chance of +1 gem (`gameplay.drops.BonusGemsListener`). Gems = diamond, emerald, lapis lazuli, quartz, amethyst shard. One roll per block, on the first gem stack, above 100% gives several. No bonus on blocks a player placed, or on Silk Touch drops (they are not gems). Geode does not keep Magnet (the docs give it only the gems Trait). Names: Geode Pickaxe / Pioche de géode. Grid `AAA / DPG` (A amethyst block, D diamond, P Magnetite Pickaxe, G Gem Setting).
  - **Ender** (Mining 22, consumes the Geode Pickaxe) = Trait `ender_drops`: the block's drops go to the Ender Chest (`MagnetListener`), before Magnet. What does not fit stays on the ground (or is pulled to the inventory if a Magnet is installed). Only the block's own drops, not the items lying nearby. Names: Ender Pickaxe / Pioche de l'Ender. Grid `ESE / BPB / _C_` (E eye of ender, S shulker shell, B diamond block, P Geode Pickaxe, C Ender Chest).
- Obsidian and Tunneler built (#77, 2026-11-28). Small decisions by Claude, starting values in config `traits.obsidian_pickaxe`, `traits.tunneler`: **Obsidian** = Sturdy 95% (`sturdy` Trait binding: 95% of durability use is spared; installed Sturdy Runes stack, Rank 1 already reaches 100%) + 20% slower, Capacity +3, Harvest Tier diamond (speed and durability come from Epic: `tools.epic-speed`, `tools.epic-durability`). **Tunneler** = `tunneler` Trait flag + 20% slower, Capacity -3. Tunneler breaks the 3×3 square around the block, facing the side the player mined (`gameplay.veins.TunnelScan`; the side comes from the click, or the look direction if unseen), only pickaxe-mineable blocks, never bedrock, through `MultiBreak`: every block gives full XP and a Cache roll and **wears the tool** (that is the "more durability use": up to 9 blocks per swing; Sturdy applies per block). Names: Obsidian Pickaxe / Pioche d'obsidienne, Tunneler / Tunnelier. Recipes: Obsidian (Mining 18) grid `DPD` / `GIP` (D diamond block, P Abyssal Plate, G ghast tear, I Ironbound Pickaxe); Tunneler (Mining 20) grid `DKD` / `SRK` (D diamond block, K Deep Core, S sticky piston, R Redstone Pickaxe). Both consume the previous pickaxe, so Runes carry over.
- Worldpick and Briseroc built (#78, 2026-11-28). Small decisions by Claude, starting values, can be tuned later:
  - **Worldpick** (FR: Pioche du Monde) keeps **every extra of the 5 pickaxes it consumes**, all always on (no Place check, main hand), Alfred's decision. Config `traits.worldpick`: `trait_affinity_everywhere` **+25% mining speed** (was +10%), `smelt` **50%** (Fiery has 25), `glow` (same light as Lichen, `tools.traits.glow-light`), `echo_ping` (as Echo), `no_water_penalty` + `no_air_penalty` (as Prismarine), `trait_everywhere_move_speed` **+10%** move speed (Emerald has it only in Mountains). Capacity 18. Recipe unlocked from the start (no level, no Blueprint): it only needs its five biome pickaxes, which are consumed so Runes carry over. Grid `LPE / BCB / FXM` (L Lichen, P Prismarine, E Emerald, F Fiery, X Echo, C Legendary Core, B beacon, M emerald block).
  - **Briseroc** (Alfred's decision, it must not be weaker than the Obsidian Pickaxe it consumes) = four Traits (config `traits.briseroc`): `sturdy` **95%** (same binding and value as Obsidian, `traits.obsidian_pickaxe.sturdy_percent`, but **not** its 20% slowness); `triple_ores` **40% chance that all drops of an ore are tripled** (`gameplay.drops.TripleOresListener`; one roll per block, ores a player placed are left alone, stacks with Fortune, runs before Magnet; above 100% always triples, never more than x3); `haste` **+20% mining speed**, always on (`traits.briseroc.speed`); and `darkness_repair` (`gameplay.durability.DarknessRepair`): **2 durability points per second** while held in the main hand in total darkness (light level 0 at the eyes, sky light included, so deep caves or sealed rooms, not the surface at night). A Broken Briseroc is repaired too. Capacity 18. Recipe is the Blueprint one (Obsidian Pickaxe consumed); grid `NHN / BCB / _O_` (N netherite block, H heart of the sea, B beacon, C Legendary Core, O Obsidian Pickaxe).
- Briseroc Blueprint: guaranteed at Mining Level 22 (config `blueprints.milestones`; the Blueprint is registered in `CoreBlueprintsModule`).
- Mining Relics built (#79, 2026-11-28). Small decisions by Claude, starting values in config `traits.warden_pickaxe` and `structure-loot`, can be tuned later. Both are Legendary, diamond tier, Capacity 18, no recipe. Names: Warden Pickaxe / Pioche du Gardien, Starbreaker / Fendeur d'étoiles.
  - The Warden Pickaxe Trait text says "16 blocks" in the lang files (hardcoded). If `traits.warden_pickaxe.radius` changes, change the text too.
  - **Warden Pickaxe** = Trait `warden_sonar` (value = radius, 16, the most the sonar allows; `gameplay.detection.SonarPing`). Changed 2026-11-28 at Alfred's request: no block to break any more. Like the Echo ping it **pings by itself** every `interval-seconds` (10) while held in the main hand, and outlines every ore within the radius around the player (Block Reveal, aqua) for `seconds` (8). It stacks with Echo and Ore Sense (they only add outlines). Config: `traits.warden_pickaxe.radius`, `.interval-seconds`, `.seconds`. The "16 blocks" in the lang text is hardcoded: change it with the radius.
  - **Starbreaker** = Trait `starbreaker` flag: the Tunneler's tunnel, 5×5 instead of 3×3 (`TunnelerListener`, `TunnelScan.square` with a radius): up to 24 extra blocks, facing the side mined. Mining forward (a side face), the 5×5 is centered on the **block above** the mined one, so the player does not have to aim at the upper row; mining up or down it stays centered (changed 2026-11-28 at Alfred's request; the Tunneler stays centered). Only pickaxe blocks, never bedrock, each through `MultiBreak` (full XP, Cache roll, durability per block). **No speed loss**: no `haste` malus, unlike the Tunneler.
  - **Where they are found** (all through `structure-loot`, with the Mining Level 25 gate): Warden Pickaxe in Ancient City chests (1%); Starbreaker in Trial Chambers vaults (0.5% normal vault, 1.5% ominous vault; `VaultLootListener`, on `BlockDispenseLootEvent`, key = the vault's loot table); both from **Legendary-tier Mining Quests** (2% each, table `rune:quests/mining`, rolled by `QuestTracker` when the Quest ends). Pickaxe Relics never come from other Jobs' Quests. Test: `/rune give warden_pickaxe`, `/rune give starbreaker`, `/rune debug loot-chest chests/ancient_city`.
- Relics: Ancient City chests (Warden Pickaxe), Trial Vault chests (Starbreaker), and ultra-rare Legendary-tier Mining Quest rewards; only for players at Mining Level 25+.
- Worldheart: no Blueprint; recipe = Warden Pickaxe + Starbreaker + 2 Legendary Cores + 4 netherite blocks + 2 beacons + 1 heavy core + 16 echo shards. Ores pulled by its click give full XP and a Cache roll each.
- Worldheart built (#80, 2026-11-29). Small decisions by Claude, starting values in config `traits.worldheart`, can be tuned later:
  - **Recipe that is built** (Mining 25, the Relic level; both Relics consumed so Runes carry over): grid `NWN / CHC / BSB` = W Warden Pickaxe, S Starbreaker, C Legendary Core (x2), N netherite block (x2), B beacon (x2), H heavy core. **The 3×3 grid has 9 cells**, so 2 of the 4 netherite blocks and the 16 echo shards are left out (the 2 Legendary Cores already hold 4 echo shards), like the Yggdrasil's saplings. The table above keeps the full wish list.
  - **Trait**: three bindings. `starbreaker` (the 5×5 with no speed loss, `TunnelerListener`); `ore_ping` = 24: each ore the player mines **with their own break** (not the 5×5's or the pull's, so it never chains) outlines every ore within 24 blocks of it for 8 s (`gameplay.detection.OrePing`, fires `OreRevealEvent`, outline aqua); `ore_pull` = 16 (`gameplay.detection.OrePull`).
  - **Ping cap**: the ping outlines at most **64 ores** (nearest to the broken ore first, `max-ores`, same key as the pull): each outline is one entity spawned on the main thread. Ore Sense and `/rune debug reveal` fire `OreRevealEvent` too (drawn by `OreRevealListener`), so the pull sees their ores.
  - **Pull**: right-click, in air or on a block. It takes every ore the player currently sees outlined (from any reveal source: Ore Sense, Echo, the Warden's sonar, Worldheart; `RevealedOres` remembers them until their outline ends) within 16 blocks, nearest first, **at most 64 per click** (`max-ores`: a click breaks them all in one tick, which can lag; the rest stay outlined). Each is broken as the player (`MultiBreak`): **full Job XP, a Cache roll, Fortune/Smelt/Triple Ores and tool wear per ore**. The drops go into the inventory (what does not fit stays on the ground). **Cooldown 5 s** (`cooldown-seconds`); with no outlined ore in range the action bar says so and there is no cooldown.
  - Names: Worldheart / Cœur du Monde. Test: `/rune give worldheart`.

## Components (shared with every Job)
| Component | Recipe | Used by |
|---|---|---|
| Reinforced Handle | 2 sticks + 1 iron ingot + 1 leather | Every Uncommon+ tool and weapon |
| Reinforced Lining | 2 leather + 1 wool + 1 iron ingot | Every Uncommon+ armor piece |
| Gem Setting | 1 gold ingot + 4 gold nuggets | Rare tools and armor |
| Echo Lens | 4 echo shards + 1 amethyst shard + 1 tinted glass | Detection effects (pickaxe, scoped bow…) |
| Deep Core | 4 deepslate + 4 amethyst shards + 1 diamond | Epic Mining gear and armor, Alchemy |
| Abyssal Plate | 4 obsidian + 4 crying obsidian + 1 netherite scrap | Epic tools and armor of every Job |
| Legendary Core | 1 nether star + 1 dragon head + 1 netherite ingot + 4 diamond blocks + 2 echo shards | Every craftable Legendary, every Job |

## Pickaxe recipes
| Pickaxe | Recipe |
|---|---|
| Flint | 3 flint + 2 sticks |
| Coal | 2 coal + 1 cobblestone + 2 sticks |
| Copper | Coal Pickaxe + 3 copper ingots + Reinforced Handle |
| Ironbound | Flint Pickaxe + 3 iron ingots + Reinforced Handle |
| Lichen | 2 moss blocks + 1 glow lichen + 2 glow berries + Reinforced Handle |
| Bone | 3 bone blocks + 1 skeleton skull + Reinforced Handle |
| Magnetite | 3 raw iron blocks + 1 compass + Reinforced Handle |
| Redstone | Copper Pickaxe + 2 redstone blocks + 1 diamond + Gem Setting |
| Geode | Magnetite Pickaxe + 3 amethyst blocks + 1 diamond + Gem Setting |
| Echo | Bone Pickaxe + Echo Lens + 2 diamonds |
| Fiery | 3 magma blocks + 2 blaze rods + 1 diamond + Gem Setting |
| Prismarine | 2 prismarine + 1 nautilus shell + 2 diamonds + Gem Setting |
| Emerald | 3 emeralds + 1 goat horn + 1 diamond + Gem Setting |
| Obsidian | Ironbound Pickaxe + 2 Abyssal Plates + 2 diamond blocks + 1 ghast tear |
| Tunneler | Redstone Pickaxe + 2 Deep Cores + 1 sticky piston + 2 diamond blocks |
| Ender | Geode Pickaxe + 1 Ender Chest + 1 shulker shell + 2 eyes of ender + 2 diamond blocks |
| Worldpick | Lichen + Prismarine + Emerald + Fiery + Echo Pickaxes + Legendary Core + 2 beacons + 1 emerald block |
| Briseroc | Obsidian Pickaxe + Legendary Core + 2 beacons + 2 netherite blocks + 1 heart of the sea (Blueprint required) |
| Worldheart | Warden Pickaxe + Starbreaker + 2 Legendary Cores + 4 netherite blocks + 2 beacons + 1 heavy core + 16 echo shards |

## Biome pickaxes: built decisions

Lichen, Fiery, Emerald, Prismarine (2026-11-21, #76, Alfred decided the values, `content.items.CoreItemsModule`, `BiomePickaxeRulesModule`, `gameplay.runes.HeldTraits`): built on Traits (#178). Each has an Affinity Trait (+`tools.traits.affinity` = 10% mining speed in its Place, same as an Affinity Rune at Rank 1) plus one extra. New Places: **Mountains** (meadow, grove, snowy_slopes, jagged_peaks, frozen_peaks, stony_peaks, windswept_hills, windswept_gravelly_hills), **Ocean** (every `*_ocean` biome, incl. deep, warm, lukewarm, cold, frozen) and **Nether** (the 5 Nether biomes). The new Places do not create Affinity Runes (not decided); the Trait speed effects are `trait_affinity_nether|mountains|ocean` (Lichen reuses `affinity_lush_caves`). Extras: **Lichen** = `glow` (light level `tools.traits.glow-light` = 12 at the player's head, main hand only; an invisible Light block sent to players within 64 blocks, never placed in the world, moves with the player, removed when the tool is put away) and Capacity +1, tier stone (-1); **Fiery** = `smelt` 25 (`tools.traits.fiery-smelt`, everywhere); **Emerald** = `trait_mountain_move_speed` +10% move speed in Mountains while held (`tools.traits.mountain-move-speed`); **Prismarine** = `no_water_penalty` and `no_air_penalty`: while held, the vanilla x5 slower mining underwater (submerged mining speed +0.8) and when not on the ground (block break speed x5) are cancelled. `HeldTraits` checks the main-hand tool every 2 ticks. Unlock levels and ingredients are in the Pickaxe recipes table above (Lichen 6, Fiery 10, Emerald 13, Prismarine 14; the Rare ones use a Gem Setting). Decided (Alfred delegated the biome lists, 2026-11-22, can be tuned later): the biome lists of Mountains, Ocean and Nether above. Grid layouts (small call, decided in review, can be tuned later; M = main ingredient, `_` = empty): **Lichen** `MLM` / `BHB` (M moss block, L glow lichen, B glow berries, H Reinforced Handle); **Fiery** `MMM` / `RDR` / `_G_` (M magma block, R blaze rod, D diamond, G Gem Setting); **Emerald** `EEE` / `HDG` (E emerald, H goat horn, D diamond, G Gem Setting); **Prismarine** `PNP` / `DGD` (P prismarine, N nautilus shell, D diamond, G Gem Setting). Also decided: "floating" = not on the ground (also true when swimming or jumping); the Light block is not placed when the head is inside a block or water.

## Mining Runes
Generic effects fit pickaxe, axe and shovel; cave/ore effects are pickaxe-only.

| Rune | Rarity | Max Rank | Per Rank | Fits |
|---|---|---|---|---|
| Haste | Common | 5 | +8% mining speed | pickaxe, axe, shovel |
| Sturdy | Common | 4 | −25% durability use | pickaxe, axe, shovel |
| Specialist: <ore> | Common | 3 | +20% speed on one ore | pickaxe |
| Fortune | Uncommon | 3 | +15% chance of +1 drop | pickaxe, axe, shovel |
| Magnet | Uncommon | 3 | Pull radius +2 blocks | pickaxe, axe, shovel |
| Ore Sense | Uncommon | 3 | +5% chance to outline nearby ores | pickaxe |
| Affinity: <place> | Uncommon | 3 | +10% speed in one place (Lush Caves, Dripstone, Deep Dark, Mineshaft, Mountains…; forest places for axes) | pickaxe (cave / mining places) or axe (forest places) |
| Deepstride | Uncommon | none | Mine faster (+20% mining speed) below Y 0, +16 Y per Rank | pickaxe |
| Smelt | Rare | 3 | +25% smelt chance | pickaxe, axe, shovel |
| Cache Hunter | Rare | 3 | +15% Rune Cache chance | pickaxe, axe, shovel |
| Ore Dash *(Active)* | Rare | 3 | Dash to the ore you look at, range 8/12/16, cooldown 10 s | pickaxe |
| Blast Mine *(Active)* | Epic | 3 | For 3 s every block you mine explodes 3×3, cooldown 30 → 10 s | pickaxe |
| Ore Bloom | Epic | 5 | Mining an ore: +8% chance a neighbouring stone becomes that ore | pickaxe |
| Silk Touch | Epic | 1 | Blocks drop themselves; disables Fortune, Smelt, Ore Bloom | pickaxe, axe, shovel |
| Great Blast *(Active)* | Legendary | 3 | For 3 s every block you mine explodes 3×3×3, cooldown 60 → 20 s | pickaxe |
| Veinminer | Legendary | 3 | Mines a vein of ores: 8 / 16 / 32 blocks | pickaxe |

- Each variant (Affinity: Lush Caves, Specialist: Iron…) is a separate Rune. Affinity Runes can appear in their place's chest loot.
- Speed Runes (Haste, Specialist, Affinity; `gameplay.runes.SpeedBonuses`, `content.runes.SpeedRunesModule`): each variant is its own Rune and its own effect id (`haste`, `specialist_iron`, `affinity_taiga`…). The speed of all installed Runes that apply is summed (Stacking), then applied to the player's block break speed (× 1 + total/100) when a block starts to break, so it follows the tool in hand, the block and the Place. Per-Rank values and Max Ranks are in config (`runes.speed.*`). Affinity fits pickaxes in cave and mining Places (Lush Caves, Mineshaft) and axes only in forest Places (Taiga). Specialist ores: coal, copper, iron, gold, redstone, lapis, diamond, emerald (with deepslate variants). Specialist: <wood> is not built.
- Ore Bloom: bloomed ores give full XP and can bloom again. Does not work with Silk Touch.
- **Rune descriptions** (#269, small decisions by Claude, can be tuned later): every Mining and Woodcutting Rune has a `.desc` template in `lang/<language>/rune_descriptions.json` (Haste, Fortune and Smelt were already in `speed_runes.json` and `items.json`). Variants share one template per family: `specialist_ore`, `specialist_wood`, `affinity`, `sanctuary`, with `{target}` filled from `rune.target.ore.<ore>`, `rune.target.wood.<wood>` or `rune.place.<place>` (`Rune.withDescriptionTemplate`). Extra values: Deepstride `{speed}`, Ore Sense `{radius}` and `{seconds}`, Blast Mine and Great Blast `{seconds}`, Sanctuary `{regeneration}` and `{resistance}` (the levels at that Rank). Texts are kept short (2 lines at most, about 55 characters). Test: `RuneDescriptionCoverageTest` (tagged `everything-enabled`, runs in its own `testEverythingEnabled` task after `test`, because enabling every module leaves MockBukkit state behind). It fails for a non-test Rune with no description in EN or FR, an unprovided placeholder, or a text over 2 lines (measured with the real `{target}`).
- Sturdy, Magnet, Cache Hunter (built in #67; small decisions made by Claude, starting values in config `runes.sturdy`, `runes.magnet`, `runes.cache_hunter`, can be tuned later). Names: Rune of Sturdiness / Robustesse, Rune of Magnetism / Magnétisme, Rune of Cache Hunting / Chasse aux Caches.
  - **Sturdy** (`gameplay.durability`): each point of durability damage is spared with the chance of the Rune (25% per Rank, like vanilla Unbreaking), so on average the tool loses 25% less per Rank. Stacking is capped at 100%: **Rank 4 makes the tool lose no durability.** Rune Tools only. A negative Sturdy (Tempest Axe, −50%) is summed with the Ranks first, then the 100% cap applies: Rank 4 + Tempest = 50% spared.
  - **Magnet** (`gameplay.drops.MagnetListener`): the radius is 2 blocks per Rank (2 / 4 / 6), around the broken block. The block's own drops (after Fortune and Smelt) go straight into the inventory, and so do the dropped items lying within the radius (Rune Caches, and the drops of a Veinminer or Tunneler break once those are built). Items a player threw are left alone. What does not fit in the inventory stays on the ground. Silk Touch drops are spawned before the pull, so they are not caught (a known gap).
    - Known gap, accepted: Magnet does not pull drops made by `breakNaturally()`: the extra logs of a Felled Tree (`FelledTreeTraitListener`) and leaves (`LeafListener`).
  - **Cache Hunter** (`gameplay.caches.CacheDropListener`): +15% per Rank is **relative** to the Cache chance (XP × 0.05%): diamond ore 1.5% becomes 1.725% at Rank 1 and 2.175% at Rank 3. An absolute +15% would turn stone into a Cache machine. It reads the tool of the Job Action, so it follows the tool in hand. Stacks with a Trait that uses `cache_hunter`.
- Ore Runes (decided by Alfred, built in #68; numbers in config under `runes.deepstride`, `runes.ore_sense`, `runes.ore_bloom`, all starting values):
  - **Stone family** (`gameplay.runes.StoneFamily`): stone, deepslate, granite, diorite, andesite, tuff, netherrack.
  - **Deepstride**: the Rune's value is the depth line. Rank 1 works below Y 0, each Rank moves the line up 16. Below the line the player gets +20% mining speed (through `SpeedBonuses.registerByValue`, so each installed Deepstride adds its 20% when the player is under its own line). Pickaxe only. Not built: move speed (the docs say "move faster", Alfred decided mining speed).
  - **Ore Sense**: each stone-family block broken rolls the chance (5% per Rank). On success, every ore in a cube of 8 blocks each way around the broken block (17×17×17) is outlined with Block Reveal (aqua) for 5 s. Effect id `ore_sense`; the Bone Pickaxe Trait will reuse it. It lives in `visuals.reveal` (it only shows things), so Content and Gameplay never depend on Visuals.
  - **Ore Bloom**: each ore mined rolls the chance (8% per Rank, stacking above 100% gives several blooms). One random neighbour among the 6 faces that is stone-family becomes the same ore: deepslate variant for deepslate, Nether ore for netherrack. An ore has no variant in the wrong stone (iron never grows in netherrack, Nether gold never in stone, ancient debris never blooms). Neighbours that Block Tracking remembers (placed, fluid, grown) are skipped so placed stone cannot be farmed. A bloomed ore is not tagged, so it gives full XP and can bloom again. A small particle burst shows the bloom. Silk Touch turns it off (`Stacking`).
  - Runes use the `test_rune` model until Rune art exists.
- **Veinminer** (built in #69; numbers in config under `runes.veinminer`, starting values: base 8, ratio 2, max-rank 3; the value does not grow by a fixed step, it doubles per Rank, so `RankValues.multiplied`). Legendary, pickaxe only. When the player mines a natural ore with a tool, every ore of the same kind that touches it (sides, edges and corners; deepslate and plain ore of one kind count as the same) is mined too, nearest first, up to the cap: 8 / 16 / 32 blocks **including the first one**. Ores that Block Tracking remembers (placed, grown, fluid) are left alone and cut the vein. Stone and other ores are not part of the vein. It is always on (no sneak toggle). Silk Touch does not turn it off. The tool pays durability for every block and Fortune, Smelt and drops apply per block.
  - **Shared multi-block break** (`gameplay.veins.MultiBreak` + `VeinScan`): breaks each block as the player (`Player#breakBlock` inside `Triggers.asEffect`), so every block fires the normal break events: full Job XP, Cache roll, drops, Quests, Mastery. The breaks have cause `EFFECT`, and only a `TOOL` break starts a vein, so effects never chain. Tunneler, Blast Mine, Treefeller and the others should reuse it. The loop stops when the held item is no longer a Rune item, or when it is Broken (same check as Woodcutting).
  - Runes use the `veinminer` model (art-direction: diamond vein).
- **Ore Dash, Blast Mine, Great Blast** (built in #70, 2026-11-28; Active Runes, pickaxe only, numbers in config under `runes.ore_dash`, `runes.blast_mine`, `runes.great_blast`; small decisions by Claude, starting values, can be tuned later; `content.runes.ActiveMiningRunesModule`, `BlastListener`, `gameplay.blast`, `gameplay.detection.VisibleOre`). Names: Rune of Ore Dash / Rune de Bond minier, Rune of Blast Mine / Rune d'Explosion minière, Rune of Great Blast / Rune de Grande Explosion. Real textures, Rank layered models.
  - **Ore Dash** (Rare, Max Rank 3): value = range 8 / 12 / 16 blocks. **Rule (decided by Alfred, 2026-11-28): the dash Runes (Ore Dash, Tree Dash) dash into the block you are looking at**, not the nearest one. The click pushes the player to the **ore they look at** within range (any ore, deepslate and Nether included, and ancient debris): one ray trace, no scan. Not looking at an ore in range: the action bar says so and **there is no cooldown**. Made stronger and usable sooner after the first test (starting values, can be tuned): cooldown **10 s** (was 20) at every Rank, push `speed-per-block` 0.3, `max-speed` 3.0, `lift` 0.5 (Tree Dash keeps 0.2 / 2.5 / 0.4).
  - **Blast Mine** (Epic, Max Rank 3): changed by Alfred's request (2026-11-28, "3×3 per 30 s is too weak"): the click opens a **3-second window** (`armed-seconds`). During the window **every pickaxe block** the player mines with that tool also breaks the 8 blocks around it in a **3×3 square flat to the face they mine** (the face their look hits). Cooldown 30 / 20 / 10 s, starting at the click.
  - **Great Blast** (Legendary, Max Rank 3): same 3-second window, but the **26 blocks of the 3×3×3 cube** around each mined block. Cooldown 60 / 40 / 20 s. If both windows are open, Great Blast goes off and Blast Mine waits.
  - Common rules: the window ends after `armed-seconds` (3) or when the player leaves. A block that is not a pickaxe block (dirt, wood) or a tool without the Rune does not blast, and costs nothing. The blast takes only **breakable pickaxe blocks** (`Tag.MINEABLE_PICKAXE`, not air, not bedrock): stone, ores, but not dirt or logs. Each block goes through the shared multi-block break (`MultiBreak`): full XP, Cache roll, drops, Fortune/Smelt and durability per block. Blocks broken by a blast never start another blast or a Veinminer. Blocks that Block Tracking remembers are broken too (they give 0 XP anyway).
- Silk-touched ore gives normal XP when first broken; once placed it gives 0.

## Mining armor ("deeper = stronger")
Each piece's Trait scales with depth; each piece has its own scale, default linear from Y 64 (0%) to Y −64 (100%). Protection follows vanilla by Rarity (Common ≈ leather, Uncommon ≈ chainmail, Rare ≈ iron, Epic ≈ diamond, Legendary ≈ netherite), overridable per piece. Capacity fixed (no Mastery).

Unlock levels: Common 3, Uncommon 7, Rare 12, Epic 18, Legendary by Blueprint.

**Built so far (Common to Epic):** the 16 pieces (`miners_*`, `cavers_*` / `reinforced_chestplate`, `drillers_helm` / `drillers_cuirass` / `drillers_leggings` / `drillers_boots`, `abyssal_helm` / `abyssal_cuirass` / `abyssal_leggings` / `abyssal_boots`) with their recipes (Mining 3, 7, 12, 18). Each piece consumes the piece of the previous Rarity (an Upgrade). **Legendary pieces built (2026-11-28, #83):** Crown of the Depths, Heart of the Mountain, Roots of the World, Step of the Chasm (FR: Couronne des Profondeurs, Cœur de la Montagne, Racines du Monde, Pas du Gouffre). Each is a Blueprint recipe (`CoreBlueprintsModule`) that consumes the Epic piece. Grids are small calls by Claude, can be tuned later (N netherite block, C Legendary Core, B beacon): Crown `NWN / HCB` (W wither skeleton skull, H Abyssal Helm); Heart `NEN / BCB / _H_` (E emerald block, H Abyssal Cuirass); Roots `NRN / LCB / R__` (R mangrove roots, L Abyssal Leggings); Step `NYN / FCB` (Y honey block, F Abyssal Boots). Blueprint sources wired: **Crown** = Ancient City chests (config `structure-loot`, already there), **Heart** = Mining Level 30 (config `blueprints.milestones`, already there). **Roots** = Legendary-tier Mining Quest (config `structure-loot`, `rune:quests/mining`, 2%, Mining 25), **Step** = Trial Chambers Ominous Vault (config `structure-loot`, 1.5%, Mining 20); both wired in config (2026-11-29). Backfill of the Mining 30 milestone for players already past it is not built. Grid layouts (decided by Alfred, 2026-11-22, final for now, can be tuned later): the ones in `CoreCraftingModule`. The unlock levels (3, 7, 12, 18) are literals there; moving them to config is a separate change. The depth scale is `gameplay.items.DepthScale`, with `armor.depth.top-y` / `bottom-y` in config (64 / −64). **The Trait effects (light, damage reduction, sneak speed, fall damage) and their maximum values are not built:** the pieces only carry a Trait id (`mining_light_radius`, `mining_damage_reduction`, `mining_sneak_speed`, `mining_fall_reduction`). Each piece has its inventory icon (textures v3). The worn look (`equipment/mining_<rarity>.json`) exists in the pack but is not wired: pieces still show as leather when worn. Woodcutting armor icons exist but the pieces are not registered yet.

| Slot | Trait | Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|---|---|
| Helmet | Light radius | Miner's Helmet | Caver's Helmet | Driller's Helm | Abyssal Helm | Crown of the Depths |
| Chestplate | Damage reduction | Miner's Vest | Reinforced Chestplate | Driller's Cuirass | Abyssal Cuirass | Heart of the Mountain |
| Leggings | Mining speed while sneaking | Miner's Trousers | Caver's Leggings | Driller's Leggings | Abyssal Leggings | Roots of the World |
| Boots | Fall damage reduction | Miner's Boots | Caver's Boots | Driller's Boots | Abyssal Boots | Step of the Chasm |

### Armor recipes
| Piece | Recipe |
|---|---|
| Miner's Helmet | 4 leather + 1 candle |
| Caver's Helmet | Miner's Helmet + 3 copper ingots + 1 lantern + Reinforced Lining |
| Driller's Helm | Caver's Helmet + 2 diamonds + 1 soul lantern + Gem Setting |
| Abyssal Helm | Driller's Helm + Abyssal Plate + Echo Lens + 2 diamond blocks + 1 sea lantern |
| Crown of the Depths | Abyssal Helm + Legendary Core + 1 beacon + 2 netherite blocks + 1 wither skeleton skull |
| Miner's Vest | 6 leather + 2 copper ingots |
| Reinforced Chestplate | Miner's Vest + 4 iron ingots + Reinforced Lining |
| Driller's Cuirass | Reinforced Chestplate + 3 diamonds + 1 shield + Gem Setting |
| Abyssal Cuirass | Driller's Cuirass + 2 Abyssal Plates + Deep Core + 2 diamond blocks |
| Heart of the Mountain | Abyssal Cuirass + Legendary Core + 2 beacons + 2 netherite blocks + 1 emerald block |
| Miner's Trousers | 5 leather + 2 string |
| Caver's Leggings | Miner's Trousers + 3 iron ingots + 1 piston + Reinforced Lining |
| Driller's Leggings | Caver's Leggings + 2 diamonds + 2 redstone blocks + Gem Setting |
| Abyssal Leggings | Driller's Leggings + Abyssal Plate + Deep Core + 2 diamond blocks |
| Roots of the World | Abyssal Leggings + Legendary Core + 1 beacon + 2 netherite blocks + 2 mangrove roots |
| Miner's Boots | 4 leather + 1 wool |
| Caver's Boots | Miner's Boots + 2 iron ingots + 1 slime block + Reinforced Lining |
| Driller's Boots | Caver's Boots + 2 diamonds + 2 feathers + 1 phantom membrane + Gem Setting |
| Abyssal Boots | Driller's Boots + Abyssal Plate + 2 phantom membranes + 2 diamond blocks |
| Step of the Chasm | Abyssal Boots + Legendary Core + 1 beacon + 2 netherite blocks + 1 honey block |

### Legendary armor Blueprints
| Piece | Blueprint source |
|---|---|
| Crown of the Depths | Ancient City chests (Mining 20+) |
| Heart of the Mountain | Guaranteed at Mining Level 30 |
| Roots of the World | Legendary-tier Mining Quest reward |
| Step of the Chasm | Trial Chambers Ominous Vault |

## Mining Quests
Quest Types at launch: Collect ("mine 20 iron"), Place ("mine 50 blocks in a Mineshaft"), Depth ("mine 10 ores below Y −32"), Tool ("mine 100 blocks with a Coal Pickaxe"). Each is drawn at a Quest Tier (see `design-decisions.md`). Later: Challenge ("without placing torches", timed). Legendary-tier Mining Quests can, ultra-rarely, reward pickaxe Relics; Legendary-tier Quests can reward the Roots of the World Blueprint.

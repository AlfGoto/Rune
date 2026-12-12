# Farming — design (grilling session, 2026-11-29)

Terms are defined in `../../CONTEXT.md`. Every number lives in config and will be tuned by playtesting. Names are translated (English default + French). Decided by Alfred unless marked "proposed by Claude" (small decisions, tunable).

**Farming** (FR: **Agriculture**) — the Job for harvesting crops at full growth.

## Scope & XP rules (decided by Alfred, 2026-11-29)
- **A Job Action is a Harvest**: breaking (or right-clicking, for berries) a crop **at full growth**. The block decides the Job, not the tool: harvesting by hand or with any tool counts. Pumpkins, melons, cocoa and bamboo (axe-tag crops) are Farming, not Woodcutting.
- **Crops are the exception to the `placed` rule.** A planted seed is `placed`, so the usual "placed blocks give 0 XP" would give Farming nothing. For crops, XP depends on the crop having **grown**, not on who planted it:
  - Age crops (wheat, carrots, potatoes, beetroot, nether wart, cocoa, sweet berries, torchflower, pitcher plant): only at the last growth stage. Breaking one early gives 0 XP.
  - Pumpkins and melons: the fruit block grown by a stem. A fruit a player placed is `placed` (0).
  - Sugar cane, cactus, bamboo, kelp: every block that **grew** above the placed base counts; the placed base block gives 0.
  - Crops that generated with the world (villages…) count.
- **Cascade breaks count.** Breaking a plant block makes the blocks above it fall (cane, cactus, bamboo, kelp): each of them gives its own full XP, Cache roll and Mastery count, like a multi-block effect. Blocks broken by something other than the player (pistons, water, TNT, villagers) give 0. Effect breaks (Tunneler, Veinminer…) never start a cascade.
- **Bone meal and instant growth: ×0.25 XP and ×0.25 Mastery** (the shared rule). That covers Bloom and Verdant Heart too: a crop pushed by them is tagged like a bone-meal crop.
- **Sneaking harvests one block** (decision #310): every area effect below does nothing while sneaking, except the Verdant Heart (a passive aura: passive effects are unchanged).
- Tilling farmland, planting and wax/hoe actions give no XP.
- **Cooking is not part of Farming** (decided 2026-11-29). It has no Job for now.
- **Wild plants count only when they become harvestable** (berries, nether wart, mushrooms, kelp, sea pickles, torchflower, pitcher plant). Flowers, grass and ferns give 0. Regular vines stay with Woodcutting; cave vines are berries (Farming).
- **Berry bushes**: a right-click harvest of a fully grown bush (last stage) is one Harvest. The bush then goes back to an early stage and regrows, so each regrow cycle gives one Harvest. A right-click on a young bush gives nothing.
- Built: a berry Harvest is `PlayerHarvestBlockEvent` (right-click). Sweet berry bush at age 3 = 0.5 XP; age 2 also yields berries in vanilla but gives 0. Cave vines with berries = 0.5. **Breaking** a berry plant gives 0. A Harvest that gives XP clears the tag, so each regrow cycle starts clean. Bone-meal-grown berries are ×0.25. Brown and red mushrooms and sea pickles: a placed one gives 0; one that spread, generated or grew gives 0.5 (XP in `jobs.block-xp`).
- Account Rate: **1.0** (same as Mining; growing takes waiting time).
- **Hoes also mine** (decided by Alfred, 2026-11-29): a hoe breaks the vanilla hoe blocks (hay bales, dried kelp blocks, leaves, nether and warped wart blocks, shroomlight, sculk, moss, sponge, target blocks) and is the right tool for the slow crops (pumpkin, melon, cocoa, cactus, bamboo). So **speed Traits, Haste and Momentum are useful on hoes**. These blocks keep their own Job's XP (leaves, wart blocks, shroomlight → Woodcutting; the rest 0). Only the Harvest gives Farming XP.

## Job XP per harvest
**XP follows how long the crop takes to grow, in tiers (0.5 / 1 / 1.5 / 2 / 3). Wheat (about 24 min on moist farmland) = 1.** A crop that takes twice as long gives twice the XP, then rounds to the nearest tier, ties up. A random tick hits a block about once every 68 s, and each crop has its own growth chance per tick (decided by Alfred, 2026-11-29: compare the times with the others and the values follow).

| Harvest | Time to grow | XP |
|---|---|---|
| Beetroot | about 10 min | 0.5 |
| Wheat, carrots, potatoes | about 24 min | 1 |
| Sugar cane, cactus (per grown block) | about 18 min | 1 |
| Nether wart | about 34 min | 1.5 |
| Pumpkin, melon (the fruit) | stem about 24 min, then a fruit; about 5 min per fruit once running | 1 |
| Bamboo (per grown block) | about 3 min | 0.5 |
| Cocoa | about 11 min | 0.5 |
| Sweet berries (per harvest) | about 11 min per regrow | 0.5 |
| Glow berries (per harvest) | about 10 min | 0.5 |
| Kelp (per grown block) | about 8 min | 0.5 |
| Sea pickle, small mushrooms | spreading plants | 0.5 |
| Torchflower | about 7 min | 0.5 |
| Pitcher plant | about 17 min, Sniffer seed only | 1 *(rounded up: rare seed)* |
| Flowers, grass, ferns | — | 0 |

Beetroot, wheat, carrots, potatoes, nether wart, cane and cactus come from the game's own odds. The others are estimates from the same random-tick odds (not tested in game): they are config values, tuned after playtests.

## Rune Caches from harvesting
Same rule as every gathering Job: drop chance per harvest = `XP × 0.05%` (wheat 1/2,000). Contents: 60% Farming Runes, 40% general passive Runes.

## Hoe base stats
Default by Harvest Tier, overridable per hoe. Damage and attack speed follow vanilla hoes. Relics may exceed these.

| | Speed | Durability |
|---|---|---|
| stone-tier | 4 | 131 |
| iron-tier | 6 | 250 |
| diamond-tier (Rare) | 8 | 1,561 |
| Epic / Legendary | 12 | 2,031 |

First hoes (config `traits.flint_hoe`, `traits.stone_hoe`): Flint Hoe = +15% chance of +1 drop (Fortune), 10% slower. Stone Hoe = 15% faster, durability 100. Recipes (hoe shape, head on top, two sticks below): Flint `FF/ S/ S` (2 flint + 2 sticks), Stone `CCF/ S / S ` (2 cobblestone + 1 flint + 2 sticks). Unlock: Farming 2. The Unlock Tree Farming line uses the Reaper's Hoe model as its icon.

Farmer's Hoe (config `traits.farmers_hoe.durability` = 500, iron tier default is 250): Uncommon, Capacity 6 +2, plain, very durable. Farming 5. An Upgrade of the Flint Hoe (Runes carry over). Grid: `III/HAB` = 3 iron ingots on top; Reinforced Handle, Flint Hoe, hay bale below.

Cornucopia Hoe (config `traits.cornucopia_hoe.extra_percent` = 50): Rare, diamond tier, Capacity 10, Farming 12. An Upgrade of the Farmer's Hoe (Runes carry over). A grown pumpkin or melon drops +50% (each drop stack, rounded by a random roll: a pumpkin has a 50% chance of a second one). A fruit the player placed gives no bonus. Grid (Claude's, tunable): `MDP` / `GAM` / ` P ` (M = melon block, P = pumpkin, D = diamond, G = Gem Setting, A = Farmer's Hoe).

Copper Hoe (Farming 4, Upgrade of the Stone Hoe, Runes carry over): Uncommon, stone tier, Capacity 6, `CopperOxidation` like the Copper Pickaxe (300 crops per stage, config `tools.copper`, haste 0 / +10 / +20 / +30%, wax with a honeycomb). Only a Harvest counts (a crop at full growth; bone-meal ×0.25). Recipe (Claude's grid, same shape as the other Copper tools): `CCC` / `HS ` (C = copper ingot, H = Reinforced Handle, S = Stone Hoe).

Jungle Hoe (config `traits.jungle_hoe.extra_percent` = 50): Rare, diamond tier, Capacity 10, Farming 10. Affinity: Jungle (same value as an Affinity Rune at Rank 1; on a hoe it is a chance of +1 crop, not speed) and a 50% chance of one extra cocoa bean or bamboo per harvest (`extra_jungle_crops` Effect, stacks; above 100% gives several). Only a fully grown cocoa pod counts, and a bamboo block the player placed gives nothing extra. Recipe (Claude's grid, same shape as the Amber Shovel): `BBB` / `LGL` / ` D ` (B = bamboo block, L = jungle log, G = Gem Setting, D = diamond).

Reaper's Hoe (Farming 11, Upgrade of the Copper Hoe, Runes carry over): Rare, diamond tier, Capacity 10 −2. Momentum with the shared numbers (`tools.momentum`: up to +50% haste over 10 in a row, resets after 2 s). Only crops and hoe blocks count (not stone). A hoe block = any block in vanilla's hoe tag (`ToolKind.HOE.mineable()`). A break that does not count neither adds to Momentum nor resets it (same as the Breeze Axe with non-log blocks). A crop counts even when unripe: Momentum is speed, not XP. Recipe (Claude's grid, same shape as the Breeze Axe): `BBB` / `DHG` (B = breeze rod, D = diamond, H = Copper Hoe, G = Gem Setting).

Ocean Hoe (built, `OceanHoeModule`): Rare, diamond tier, Capacity 10, Farming 12. Trait: Affinity Ocean (same value as an Affinity Rune at Rank 1, `runes.speed.affinity.per-rank`; on a hoe it is +1 drop chance in the Ocean Place, like every Affinity) and no underwater mining penalty (`no_water_penalty`) while held. The effect `trait_affinity_ocean` is now registered as an Affinity (shared with the Prismarine Pickaxe, whose speed does not change). Recipe (Claude's grid): `KKK` / `PGP` / ` D ` (K = dried kelp block, P = sea pickle, G = Gem Setting, D = diamond).

Desert Hoe (built, `DesertHoeModule`; listener in `gameplay.farming`): Rare, diamond tier, Capacity 10, Farming 13. Trait: the Affinity: Desert effect (Desert + Badlands Place, Rank 1 value, `runes.speed.affinity.per-rank`; on a hoe it gives a **+1 drop chance**, not speed) and **cacti do not hurt**: while it is in the main hand and not Broken, cactus contact damage is cancelled (`cactus_immunity` binding). Recipe grid (Claude's, tunable): `CCC` / `SGS` / ` D ` (C = cactus, S = sandstone, G = Gem Setting, D = diamond).

## Mastery (decided 2026-12-06, issue #380)
+1 Capacity every **2,000 crops harvested** with the hoe (those that gave full XP; bone-meal ones count ×0.25), up to +75% of base Capacity. Config `tools.mastery.hoe-actions` (2000). The Gourd Cleaver counts every 500 pumpkins and melons: its own ticket adds its own count (the step is per tool kind in `ToolMastery.actionsPerCapacity`). Code: `ToolMastery.counts` (a hoe counts crops, `FarmingCrops`) and `BlockXpRules.cropMultiplier` (same crop rule as Job XP and the Copper Hoe). Berry right-click Harvests do not count yet (they are not block breaks).

## Hoes
Players start with the vanilla wooden hoe (no Capacity). First Rune hoes unlock at Farming Level 2. No Starter Recipe. Right-click rules are the shared ones (sneaking = plain hoe, so Shift + right-click still tills).

### Upgrade lines
```
SPEED   Stone Hoe (C) ─► Copper Hoe (U) ─► Reaper's Hoe (R) ─► Scythe (E, Sweep 3×3 built in)
YIELD   Flint Hoe (C) ─► Farmer's Hoe (U) ─► Cornucopia Hoe (R) ─► Horn of Plenty (L, Blueprint)
LANDS   Jungle (R) + Desert (R) + Nether (R) + Ocean (R) + Mushroom (E) ─► Demeter's Hoe (L)
RELICS  Harvest Moon, Verdant Heart
FUSED   Harvest Moon + Verdant Heart ─► Eden
OTHER   Gourd Cleaver (R, axe), Everflow Bucket (E, not a tool)
```
Like every craftable Legendary, Horn of Plenty and Demeter's Hoe keep the bonuses of the Traits they consume, without their drawbacks.

### List (names, levels, Traits proposed by Claude, tunable)
| Lvl | Hoe (EN / FR) | Rarity | Tier | Capacity | Trait |
|---|---|---|---|---|---|
| 2 | Flint Hoe / Houe en silex | Common | stone | 3 | Chance of +1 drop · mines slower |
| 2 | Stone Hoe / Houe en pierre | Common | stone | 3 −1 | Faster on hoe blocks and slow crops · less durable |
| 4 | Copper Hoe / Houe en cuivre | Uncommon | stone | 6 | Oxidation by crops harvested (300 per stage): faster at each stage on hoe blocks and slow crops; wax to lock it |
| 5 | Farmer's Hoe / Houe du fermier | Uncommon | iron | 6 +2 | Plain, very durable |
| 10 | Jungle Hoe / Houe de la jungle | Rare | diamond | 10 | Affinity: Jungle; +50% chance of an extra cocoa or bamboo |
| 11 | Reaper's Hoe / Houe du moissonneur | Rare | diamond | 10 −2 | Momentum: faster per crop or hoe block in a row, resets after 2 s |
| 12 | Cornucopia Hoe / Houe d'abondance | Rare | diamond | 10 | Pumpkins and melons drop extra |
| 12 | Ocean Hoe / Houe de l'océan | Rare | diamond | 10 | Affinity: Ocean; no underwater mining penalty |
| 13 | Desert Hoe / Houe du désert | Rare | diamond | 10 | Affinity: Desert + Badlands; cacti no longer hurt |
| 14 | Nether Hoe / Houe du Nether | Rare | diamond | 10 | Affinity: Nether; Fire Resistance while held in the Nether |
| 15 | Gourd Cleaver / Fendoir à courges *(an axe, see below)* | Rare | diamond | 10 | Gourd Vein: breaking a grown pumpkin or melon breaks the connected ones too |
| 18 | Mushroom Hoe / Houe des champignons | Epic | diamond | 14 | Affinity: Mushroom Fields; Night Vision underground |
| 20 | Scythe / Faux | Epic | diamond | 14 −3 | Built-in Sweep 3×3 · slower, more durability use; sneaking harvests one block |
| 22 (Blueprint) | Horn of Plenty / Corne d'abondance | Legendary | diamond | 18 | Keeps Cornucopia's extra drops + Sturdy 95% (no slowness); 20% chance to double a harvest; +20% speed on hoe blocks and slow crops |
| — | Demeter's Hoe / Houe de Déméter | Legendary | diamond | 18 | Affinity +25% everywhere + every extra of its 5 hoes, always on |

- Horn of Plenty Blueprint: guaranteed at Farming Level 22 (mirrors Briseroc and Elder Axe).
- Horn of Plenty (built; config `traits.horn_of_plenty`: `sturdy_percent` 95, `double_percent` 20, `speed` 20): keeps Cornucopia's `bountiful_gourds` (same `extra_percent`). `double_harvest` (stacks, above 100 gives several) doubles every drop of a Harvest: a crop at its last stage, or a grown fruit or stack plant the player did not place. Grid (Claude's, tunable): `NBN` / `LHB` / `G  ` (N = netherite block, B = beacon, L = Legendary Core, H = Cornucopia Hoe, G = enchanted golden apple).
- Affinity Traits on hoes use the Affinity effect for a hoe (see Runes below).
- Nether Hoe (built, `NetherHoeModule`; listener in `gameplay.farming`): Affinity Nether (hoe rules: +1 drop chance in the Nether Place, same value as an Affinity Rune at Rank 1, `runes.speed.affinity.per-rank`) and Fire Resistance while it is in the main hand, not Broken, and the player is in the Nether dimension (`nether_fire_resistance` binding). The effect is short (`traits.nether_fire_resistance.ticks`, 30), renewed every 10 ticks, and removed at the next check when the item changes or the player leaves. Ours = amplifier 0 and a duration of at most that; a Fire Resistance from a potion is never replaced or removed. Known limit: a potion with 30 ticks (1.5 s) or less left counts as ours, so it can be replaced and then removed on an item switch. Farming 14. Grid (Claude's layout): `WWW` / `BGB` / ` D ` (W = nether wart block, B = blaze rod, G = Gem Setting, D = diamond).

### Gourd Cleaver (decided by Alfred, 2026-11-29; details proposed by Claude)
A Rare **axe** of the Farming Job: a Veinminer for pumpkins and melons only.
- Built on the axe kind (axe Runes fit it; it mines pumpkins and melons at axe speed). It is a Farming tool, so its Mastery counts pumpkins and melons, not logs: +1 Capacity every 500.
- **Gourd Vein** (built-in Trait, no Rank): breaking a **grown** pumpkin or melon also breaks every grown pumpkin and melon connected to it (sides, edges and corners), up to **16 blocks** (config; confirmed by Alfred). Placed fruits are skipped (no XP, so no farming by placing). A stem is never broken.
- Every block gives full XP, a Cache roll and a Mastery count. Bone-meal-grown ones are ×0.25. **Sneaking breaks one block** (`MultiBreak.isSingleBlock`, decision #310).
- Recipe at Farming 15: 2 pumpkins + 2 melon blocks + 1 diamond + Gem Setting + Reinforced Handle (a standalone piece, no Upgrade). Built (`GourdCleaverModule`, `GourdVeinListener`). Grid (Claude's layout): `PMP` / `DM ` / ` GH` (P pumpkin, M melon block, D diamond, G Gem Setting, H Reinforced Handle).
- Config `traits.gourd_cleaver.max_blocks` (16) and `traits.gourd_cleaver.mastery_actions` (500). Its Mastery rule is its own (`ToolMastery.registerOwn`): it counts grown pumpkins and melons with the crop rule, never logs.
- It also cuts logs like any axe; those give Woodcutting XP as usual.

### Everflow Bucket (decided by Alfred, 2026-11-29; details proposed by Claude)
**Everflow Bucket / Seau intarissable**: a water bucket that never empties. Epic, a plain Rune item (no Capacity, no Runes), unlocked by Farming Level 20.
- Recipe: **1 water bucket in the centre + 8 blue ice around it** (`BBB / BWB / BBB`).
- Right-click places a water source like a bucket, but **the item stays full**. Cauldrons fill too, same rule.
- **It does not work in the Nether** (decided by Alfred): the click does nothing and the action bar says why. The item is never changed.
- Refused: picking up a fish or axolotl into it, and dispensers (they would empty it).
- Code idea: base material is a water bucket; the empty event is cancelled and the water is placed by hand, so the item never turns into an empty bucket.
- Indestructible like every Rune item.
- **Built (issue #400)**: `EverflowBucketModule` + `EverflowBucketListener`. A right-click on a block places a source on the clicked face (waterlogs a waterloggable block, fills a cauldron to full); a right-click in the air places it where you look (reach 5, an interaction distance, not a balancing number, so it stays in code). Before any water is set, a `BlockPlaceEvent` is fired so claim and region plugins can refuse it; if another plugin already refused the block click, nothing happens. Sneaking is needed to place water on a chest, door or other block that opens. "No Nether" is `World.isUltraWarm()`, so it also covers a custom dimension where water boils. Every vanilla bucket event on it is cancelled (empty, fill, fish/axolotl pickup, dispenser). Lava and powder snow cauldrons are left alone. No config number.

### Relics
Only for players at Farming Level 25+. Each also drops, ultra-rarely, from Legendary-tier Farming Quests. Full XP and a Cache roll on every harvested block; sneaking harvests one block.

| Relic (EN / FR) | Trait | Source |
|---|---|---|
| Harvest Moon / Lune des moissons | Right-click: harvests every mature crop in radius 12 and replants it, drops go to the inventory; cooldown 30 s | Village chests (any village) |
| Verdant Heart / Cœur verdoyant | While held, every 10 s all crops within radius 5 grow +1 stage (×0.25 XP); no cooldown | Jungle temple chests: 2% per chest, Farming 25+ (`structure-loot` in `config.yml`) |

**Harvest Moon built (issue #401)**: `content.items.HarvestMoonModule` + `HarvestMoonListener`, config `traits.harvest_moon` (radius 12, cooldown 30 s, height 3 up/down, max 1500 blocks, magnet radius 4). Trait bindings: `harvest_moon` (value = radius), `harvest_moon_cooldown` (value = seconds; Eden reuses both), built-in `replant` (one seed each from the inventory) and `magnet`. It uses the Harvest Wave scan and `AreaHarvest`. A click with nothing to harvest costs no cooldown; sneaking = plain hoe. Village chests: all 16 village tables, **1% each** (Claude's call, tunable), Farming 25+, `structure-loot` in `config.yml`. Also a Legendary Farming Quest reward (1%, #410).

### Fused Relic
| Fused Relic (EN / FR) | Made from | Trait |
|---|---|---|
| Eden / Éden | Harvest Moon + Verdant Heart + extreme materials (no Blueprint) | Harvest Moon with radius 16 and cooldown 15 s + Verdant Heart's aura at radius 8 |

**Eden built (issue #403)**: `content.items.EdenModule`, config `traits.eden` (radius 16, cooldown 15 s, aura radius 8). No code of its own: it declares the Harvest Moon bindings (`harvest_moon`, `harvest_moon_cooldown`, `replant`, `magnet`) and the Verdant Heart `verdant_aura` binding, and both Relics' listeners read them (height, max blocks and aura interval come from `traits.harvest_moon` / `traits.verdant_heart`). Recipe at Farming 25 (the Relic level), grid `NMN` / `CHC` / `BVB` (M Harvest Moon, V Verdant Heart, C Legendary Core, N netherite block, B beacon, H heavy core). Both Relics are consumed (Upgrade). The 3×3 grid has 9 cells, so **2 of the 4 netherite blocks and the enchanted golden apple are left out** (same trim as the Worldheart; decided, tunable).

### Hoe recipes
Components are shared with every Job (see `mining.md`). **No custom Find items: recipes use crops in compact form** (hay bales, melon blocks, pumpkins, dried kelp blocks, nether wart blocks), plus rare vanilla items. A crafting grid holds one item per cell, so "bulk" crops means these compact blocks (proposed by Claude, accepted 2026-11-29).

| Hoe | Recipe |
|---|---|
| Flint Hoe | 2 flint + 2 sticks |
| Stone Hoe | 2 cobblestone + 1 flint + 2 sticks |
| Copper Hoe | Stone Hoe + 3 copper ingots + Reinforced Handle |
| Farmer's Hoe | Flint Hoe + 3 iron ingots + 1 hay bale + Reinforced Handle |
| Jungle Hoe | 3 bamboo blocks + 2 jungle logs + 1 diamond + Gem Setting |
| Reaper's Hoe | Copper Hoe + 3 breeze rods + 1 diamond + Gem Setting |
| Cornucopia Hoe | Farmer's Hoe + 2 melon blocks + 2 pumpkins + 1 diamond + Gem Setting |
| Ocean Hoe | 3 dried kelp blocks + 2 sea pickles + 1 diamond + Gem Setting |
| Desert Hoe | 3 cacti + 2 sandstone + 1 diamond + Gem Setting |
| Nether Hoe | 3 nether wart blocks + 2 blaze rods + 1 diamond + Gem Setting |
| Mushroom Hoe | 3 red mushroom blocks + 2 Abyssal Plates + 2 diamond blocks + Reinforced Handle (a standalone piece, no Upgrade) |
| Scythe | Reaper's Hoe + 2 Abyssal Plates + 2 diamond blocks + 1 grindstone |
| Demeter's Hoe | Jungle + Desert + Nether + Ocean + Mushroom Hoes + Legendary Core + 2 beacons (8 cells: no emerald block, so it fits the grid) |
| Horn of Plenty (Blueprint) | Cornucopia Hoe + Legendary Core + 2 beacons + 2 netherite blocks + 1 enchanted golden apple |
| Eden (Fused) | 3×3 grid `NMN` / `CHC` / `BVB`: N = netherite block, M = Harvest Moon, C = Legendary Core, H = heavy core, B = beacon, V = Verdant Heart (trimmed from 12 ingredients to fit 9 cells, decided) |

### Demeter's Hoe details (built, issue #399)
- `DemetersHoeModule`. Farming Level 18 (the level of its last ingredient, the Mushroom Hoe). Grid (Claude's layout): `JDN` / `BLB` / `OM ` (J Jungle, D Desert, N Nether, O Ocean, M Mushroom Hoe, L Legendary Core, B beacon). All 5 hoes are consumed.
- Always on, anywhere: Affinity everywhere (`traits.demeters_hoe.affinity`, 25), the Jungle Hoe's extra cocoa/bamboo, no cactus damage, Fire Resistance in the Nether, no underwater penalty, Night Vision underground. No drawbacks (the biome hoes have none).
- The 5 hoes' listeners read the Trait bindings, so Demeter's Hoe only declares the same bindings; their config values (`jungle_hoe.extra_percent`, etc.) apply to it too.

### Mushroom Hoe details (decided in #390)
- "Underground" = no sky light at the player's block (no other Trait defines it).
- Night Vision is renewed every 10 ticks while the hoe is in the main hand and unbroken, and removed on the surface. A longer Night Vision (potion, beacon) is never replaced.
- The Nether and the End have no sky light, so the hoe gives Night Vision there too (kept on purpose).
- Recipe grid: `MMM / PDP / DH ` (M red mushroom block, P Abyssal Plate, D diamond block, H Reinforced Handle).

## Farming Runes
Generic Runes that already fit tools get the hoe as a new Fit: Haste, Sturdy, Fortune, Magnet, Smelt, Cache Hunter. Silk Touch does not fit hoes (nothing to change on crops). Fortune and Smelt only work on a mature crop (the `placed` check is replaced by the growth rule above). A bone-meal crop (tag `grown-bonemeal`) gets neither, like its ×0.25 XP. Haste speeds up the hoe blocks and slow crops (see Scope). The Gourd Cleaver takes the axe Fits.

**Area rules, shared by every effect below**: only **mature** crops are harvested, young crops are never touched or trampled; every block gives full XP, a Cache roll and a Mastery count; each crop harvested by an area effect is replanted when the hoe carries **Replant**; sneaking harvests one block.

| Rune (EN / FR) | Rarity | Max Rank | Per Rank | Fits |
|---|---|---|---|---|
| Specialist: <crop> / Spécialiste : <culture> | Common | 3 | +10% chance of +1 drop on one crop *(speed means nothing on instant-break crops)* | hoe |
| Affinity: <place> | Uncommon | 3 | +10% chance of +1 drop in one place, on a hoe | pickaxe, axe, shovel, hoe |
| Replant / Replantation | Rare | 1 | Harvesting a mature crop replants it, using one seed from your inventory (none, no replant). The existing Rune gets the Fit `HOE` (it already replants trees for axes) | axe, hoe |
| Sweep / Fauchage | Epic | 4 | Also harvests mature crops around: 2×2, 3×3, 4×4, 5×5 (a 2×2 or 4×4 is anchored on the broken block and extends toward the direction you face) | hoe |
| Bloom / Floraison *(Active)* | Epic | 3 | Every crop within radius 3 / 5 / 7 grows +1 stage (×0.25 XP); cooldown 60 / 45 / 30 s (config `runes.bloom`; a click with nothing to grow costs no cooldown). Also grows cane, cactus and nether wart, one block at a time | hoe |
| Harvest Wave / Vague de moisson *(Active)* | Legendary | 3 | Harvests every mature crop in radius 5 / 7 / 9; cooldown 25 s → 12.5 s | hoe |

**Sweep built** (issue #392; `content.runes.SweepModule` / `SweepListener`, config `runes.sweep.max-rank` = 4) **and the shared area helper `gameplay.farming.AreaHarvest`**, which Scythe, Harvest Wave, Harvest Moon and Eden must call:
- A **mature** crop is an age crop at its last stage (wheat, carrots, potatoes, beetroots, nether wart, cocoa). Berry bushes are never broken by an area effect (they are right-click Harvests). Young crops are skipped, so they are never touched. Stack plants and fruits are not swept yet (decided small, can grow later).
- The blocks go through `MultiBreak`: full XP, Cache roll, Mastery count, tool wear. Replant needs no extra code: every break fires the normal break event, so a hoe with **Replant** replants each swept crop (one seed each from the inventory).
- Sneaking does nothing (`MultiBreak.isSingleBlock`). Only the player's own break of a **mature** crop starts a sweep: breaking a young crop starts none, and an effect break never starts another.
- Shape, same height as the broken crop: Rank 1 to 4 = 2×2, 3×3, 4×4, 5×5. Odd sizes are centred on the broken block. Even sizes are anchored on it and go **forward** (the way the player faces) `size − 1` blocks, and sideways from `size/2 − 1` blocks left to `size/2` blocks right (2×2: forward and to the right; 4×4: 1 left, 2 right). Tunable.
- Capacity Cost: Sweep Rank 4 = 8, so it needs a hoe with Capacity 8 or more.

**Harvest Wave built** (issue #396; `content.runes.HarvestWaveModule`, config `runes.harvest_wave`): radius 5 / 7 / 9 (a disc, 2 blocks up and down, at most 1000 crops per use), cooldown 25 / 18.75 / 12.5 s. Goes through `AreaHarvest` (mature only, full XP, Replant combo). A click with no mature crop in range shows a message and costs no cooldown.

**Scythe built** (`ScytheModule`, config `traits.scythe`): Epic diamond-tier hoe, Capacity 14 −3 = 11. It has a built-in Sweep at Rank 2 (3×3), so the mature-only rule, "sneaking harvests one block" and the shared `AreaHarvest` all come from `SweepListener`. 20% slower (`slower_percent`) and 50% more durability use (`extra_durability_percent`, a negative Sturdy). Recipe (Farming 20, an Upgrade of the Reaper's Hoe, Runes carry over): grid `DPD` / `GHP` (D diamond block, P Abyssal Plate, G grindstone, H Reaper's Hoe). Test: `/rune give scythe`.

Sweep and Harvest Wave combo with Replant. Harvest Wave is stronger than Sweep and reloads faster than Bloom.

## Farming armor ("Bounty")
**Bounty** (FR: **Abondance**, English name is a working name): the player gets **one charge per distinct crop type harvested in the last 90 s** (max 10). A crop type's charge lasts 90 s after you last harvested that type; harvesting the same type again only refreshes its timer. A Sweep or Harvest Wave that takes wheat and carrots gives two charges. Each piece's Trait scales from 0% (no charge) to 100% (10 charges), a Trait binding with the `bounty` Scale. Charges show in the action bar for a player who wears Bounty armor. Protection follows vanilla by Rarity, overridable. Capacity fixed (no Mastery). Per-slot Traits (proposed by Claude): helmet = extra-drop chance (instead of speed, which means nothing on instant crops), chestplate = damage reduction, leggings = move speed, boots = jump height + less fall damage.

**Built so far (#404): the Bounty mechanic and the four Common pieces.**
- Code: `gameplay.farming.Bounty` (one timestamp per crop type, in memory), `BountyListener` (a charge per Farming `JobActionEvent` on a block, so only natural Harvests count; area harvests give one per type), `BountyScale` (`bounty` Scale), `BountyArmorListener` (effects), `BountyChangeEvent`. Items in `content.items.FarmingArmorModule`, recipes in `content.crafting.FarmingArmorCraftingModule`, action bar in `visuals.feedback.BountyFeedback` (shown only while wearing Bounty gear).
- Config `armor.bounty`: `max-charges` 10, `reset-seconds` 90, and per Trait the value at full charges by Rarity (`extra-drop`, `damage-reduction`, `move-speed`, `jump`, `fall-reduction`). Higher Rarities are filled in config for later tickets.
- Extra drop (helmet): on a mature age crop or a stem-grown pumpkin or melon, the chance rolls once and adds one to the first drop stack. Bone-meal crops give no extra drop.
- Only crops and berry plants count as a crop type: spread mushrooms and sea pickles give XP but no charge.
- Common recipes (small decision): leather + wheat. Cap 4 leather + 1 wheat, Vest 6 + 2, Trousers 5 + 2, Boots 4 + 2.
- **Uncommon (#405):** Orchardist's Hat, Jerkin, Leggings, Boots, unlocked at Farming 7. Each is an Upgrade, one row `CRB` (small decision): the Common piece + a Reinforced Lining + a block: hay bale (Hat), melon block (Jerkin), pumpkin (Leggings), dried kelp block (Boots). Trait numbers: `armor.bounty` Uncommon column.
- **Rare (#406):** Agronomist's Hood, Cuirass, Leggings, Boots, unlocked at Farming 12. Each is an Upgrade, one row `CRB` (small decision): the Uncommon piece + a Gem Setting + a golden food: golden carrot (Hood), glistering melon slice (Cuirass), golden apple (Leggings), honey bottle (Boots). Trait numbers: `armor.bounty` Rare column (20% / 16% / +16% / +20% jump, 50% fall).
- **Epic (#407):** Verdant Helm, Cuirass, Leggings, Boots, unlocked at Farming 18. Each is an Upgrade, grid `XCX` / `P  ` (small decision): the Rare piece (C) + an Abyssal Plate (P) + 2 diamond blocks (X). No crop item. Trait numbers: `armor.bounty` Epic column (25% / 20% / +20% / +25% jump, 65% fall).
- **Legendary (#408):** Crown of Plenty, Mantle of the Harvest, Meadow Stride, Furrow Step (ids `crown_of_plenty`, `mantle_of_the_harvest`, `meadow_stride`, `furrow_step`; same ids as their Blueprints and recipes). Each is a Blueprint recipe, grid `NPN` / `C  ` (small decision): the Epic piece (P) + a Legendary Core (C) + 2 netherite blocks (N). No crop item. Trait numbers: `armor.bounty` Legendary column (30% / 25% / +25% / +35% jump, 80% fall). Sources: Crown = village chests (all 16 village chest tables: houses, workshops, temple…; 2% each, Farming 20+, config `structure-loot`), Furrow Step = pillager outpost chests (5%, Farming 20+), Mantle = guaranteed at Farming 30 (config `blueprints.milestones`, also given on join to players already past 30), Meadow Stride = Legendary-tier Farming Quest reward (2%, Farming 25+, #410).

Unlock levels: Common 3, Uncommon 7, Rare 12, Epic 18, Legendary by Blueprint.

| Slot | Trait | Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|---|---|
| Helmet | Extra-drop chance | Gardener's Cap / Casquette de jardinier | Orchardist's Hat / Chapeau d'arboriculteur | Agronomist's Hood / Capuche d'agronome | Verdant Helm / Heaume verdoyant | Crown of Plenty / Couronne d'abondance |
| Chestplate | Damage reduction | Gardener's Vest / Gilet de jardinier | Orchardist's Jerkin / Gilet d'arboriculteur | Agronomist's Cuirass / Cuirasse d'agronome | Verdant Cuirass / Cuirasse verdoyante | Mantle of the Harvest / Manteau des moissons |
| Leggings | Move speed | Gardener's Trousers / Pantalon de jardinier | Orchardist's Leggings / Jambières d'arboriculteur | Agronomist's Leggings / Jambières d'agronome | Verdant Leggings / Jambières verdoyantes | Meadow Stride / Foulée des prés |
| Boots | Jump height + less fall damage | Gardener's Boots / Bottes de jardinier | Orchardist's Boots / Bottes d'arboriculteur | Agronomist's Boots / Bottes d'agronome | Verdant Boots / Bottes verdoyantes | Furrow Step / Pas du sillon |

Values at full charges (proposed, config `armor.bounty`): extra-drop chance 10 / 15 / 20 / 25 / 30%, damage reduction 8 / 12 / 16 / 20 / 25%, move speed +8 / +12 / +16 / +20 / +25%, jump +10 / +15 / +20 / +25 / +35% and fall damage reduction 20 / 35 / 50 / 65 / 80%.

Armor recipes: each piece above Common consumes the previous one (Upgrade). Uncommon adds a Reinforced Lining, Rare a Gem Setting, Epic an Abyssal Plate + 2 diamond blocks, Legendary a Legendary Core + 2 netherite blocks, plus one compact crop or rare item per piece. Uncommon: hay bale (helmet), melon block (chestplate), pumpkin (leggings), dried kelp block (boots). Rare: golden carrot (helmet), glistering melon slice (chestplate), golden apple (leggings), honey bottle (boots). Epic and Legendary use none.

### Legendary armor Blueprints
| Piece | Blueprint source |
|---|---|
| Crown of Plenty | Village chests (Farming 20+) |
| Mantle of the Harvest | Guaranteed at Farming Level 30 |
| Meadow Stride | Rare Farming Quest reward (high Quest Tier) |
| Furrow Step | Pillager outpost chests (Farming 20+) |

Sources confirmed by Alfred (2026-11-29).

## Farming Quests (decided in #409)
Quest Types at launch (the Tier multiplies the objective); all count only harvests that gave full XP (bone-meal ones never count):

| Type (id) | Example | Base size (Common) |
|---|---|---|
| Collect (`farm_collect`) | "Harvest carrots" | 64 |
| Place (`farm_place`) | "Harvest in a Jungle" | 40 |
| Variety (`farm_variety`) | "Harvest crop types" (capped at 12) | 5 |
| Tool (`farm_tool`) | "Harvest, Copper Hoe" | 100 |

Golden carrot crops (ADR 0006) are vanilla carrot blocks, so they count for "Harvest carrots".

Later: Challenge Quests.

**Quest rewards built (#410):** a Legendary-tier Farming Quest rolls `rune:quests/farming` in `structure-loot` (Farming 25+, Claude's call, tunable): Harvest Moon 1%, Verdant Heart 1%, Meadow Stride Blueprint 2%. Same rules as the other Jobs.

## Places added
Mushroom Fields (`mushroom_fields`) for the Mushroom Hoe's Affinity: **built** (#385), with Affinity: Mushroom Fields (hoe only). Built too: Affinity on a hoe is `SpeedBonuses.registerAffinity` + `HoeAffinityListener` (on a hoe: no speed, +1 drop chance per Rank in the Place, mature crops only, none for bone-meal or young crops). Jungle, Desert + Badlands, Nether and Ocean already exist or come with their Jobs.

## Textures needed (art direction: `../art-direction.md`)
Textures are never drawn by hand: each item below is a line in `tools/texture-gen/v3/` plus a re-export. The agent prompt is `../prompts/farming-textures.md`. Strict 16×16, vanilla 26.x hoe template (T-shaped head on the 45° diagonal handle), 1 px dark outline, 3–4 shade ramps, fanciness ladder by Rarity. New palettes to add to `palettes.py`: hay/wheat gold, carrot orange, potato tan, beetroot red, pumpkin orange, melon green + red, berry red, glow-berry yellow, cocoa brown, cane green, cactus green, bamboo green, kelp dark green, nether wart red, mushroom red/brown.

### Rune Tools (25 files, `minecraft:item/handheld`)
| File | Look |
|---|---|
| `flint_hoe.png`, `stone_hoe.png` | Common: flint / stone blade, string knot |
| `copper_hoe.png` + `exposed_`, `weathered_`, `oxidized_` + 4 `waxed_` copies | the 4 oxidation stages and waxed versions with the honeycomb gloss (8 files) |
| `farmers_hoe.png` | Uncommon: iron blade, leather grip, a wheat ear tied to the knot |
| `reapers_hoe.png` | Rare: long curved sickle-like blade, gold Gem Setting knot with an amber gem |
| `cornucopia_hoe.png` | Rare: blade with a small pumpkin and melon slice hanging from the knot |
| `jungle_hoe.png`, `ocean_hoe.png`, `desert_hoe.png`, `nether_hoe.png` | Rare: each has the head tinted with its place palette (jungle leaf green, ocean kelp / prismarine, desert sand + cactus, nether crimson / wart) and a gold Gem Setting |
| `gourd_cleaver.png` | Rare, axe template: broad cleaver blade, half pumpkin orange and half melon green with a seed notch, gold Gem Setting |
| `mushroom_hoe.png` | Epic: red cap-and-spots head, dark handle + pommel |
| `scythe.png` | Epic: long single-bit scythe blade, wide head, dark handle |
| `horn_of_plenty.png` | Legendary: a golden horn-shaped head overflowing with a crop spray, gold finial, gem pommel |
| `demeters_hoe.png` | Legendary: five small gem inlays (one per biome hoe) around a golden head, gold filigree |
| `harvest_moon.png` | Relic: crescent-moon blade, pale gold with a wheat-sheaf pommel |
| `verdant_heart.png` | Relic: a vine-wrapped green heart pommel with a sprouting head |
| `eden.png` | Fused Relic: harvest-moon crescent and verdant heart merged, glowing leaf tips |

Item definitions go in `src/main/resources/pack/assets/rune/items/<id>.json` and every file is listed in `files.txt`. The Copper Hoe's item model follows the stage and the wax, like the Copper Pickaxe.

### Everflow Bucket (1 file, `minecraft:item/generated`)
- `everflow_bucket.png`: the vanilla water bucket shape with a pale blue-ice rim, a bright water surface and a small glint; Epic fanciness (extra highlight pixels, no gold).

### Rune Armor (20 icons + 10 worn layers)
- 20 icons: `gardeners_cap`, `gardeners_vest`, `gardeners_trousers`, `gardeners_boots`, then the same four for `orchardists_`, `agronomists_`, `verdant_`, and the Legendaries `crown_of_plenty`, `mantle_of_the_harvest`, `meadow_stride`, `furrow_step`.
- Looks by Rarity: Common = leather + straw (straw cap, patched vest); Uncommon = chainmail + green cloth; Rare = iron and gold + golden carrot trim; Epic = diamond + vine; Legendary = netherite + gold with a wheat-sheaf crown, an overflowing mantle, clover on the leggings and a sprout on the boots.
- 10 worn layers: `rune:farming_<rarity>` × (humanoid, humanoid_leggings), wired through the `equippable` asset like the other armor sets.

### Runes (new layers, `tools/texture-gen/v3/runes.py`)
- Logos (8×8 symbol): **Sweep** (a curved blade with a wide arc), **Bloom** (a sprout in a glowing ring), **Harvest Wave** (a wheat ear with wave lines). Replant already has its sapling logo.
- Sockets (`VARIANTS`) for Specialist: wheat, carrot, potato, beetroot, pumpkin, melon, nether wart, sugar cane, cactus, bamboo, cocoa, berries; and for Affinity: Mushroom Fields (the other Places have theirs or reuse an existing socket until the generator runs).
- Rank numerals: nothing new. Max Ranks to bake in `RUNES`: Sweep IV, Bloom III, Harvest Wave III.

### Menus and icons
- Job icon: an 8×8 mini iron hoe for the Farming Job (`JOB_SHAPES` in `icons.py`, `Glyphs.JOBS`), used by the XP action bar and the level-up subtitle.
- Jobs menu: `menu_locked_farming` (grey locked card icon) until the Job is playable.
- Unlock Tree: the Farming line icon (the Reaper's Hoe model).
- Blueprint inks: add `horn_of_plenty`, `crown_of_plenty`, `mantle_of_the_harvest`, `meadow_stride`, `furrow_step` to `BLUEPRINTS` in `blueprints.py` (no new art: they are drawn from the item textures above). Demeter's Hoe, the Gourd Cleaver and the Everflow Bucket have no Blueprint.
- Bounty: text only on the action bar, no texture.

## Decided for Alfred (2026-11-29, Claude's calls, tunable)
- **Speed**: kept on hoes (they mine hoe blocks and slow crops). Specialist and Affinity stay extra-drop chance, since speed means nothing on instant-break crops.
- **Replant**: the existing Rune gets the `HOE` Fit (no separate Rune). Built: a mature wheat, carrot, potato, beetroot, nether wart or cocoa broken with a Replant hoe is set back at age 0 one tick later, only where it can stand. It uses one seed from the player's inventory (wheat seeds, carrot, potato, beetroot seeds, nether wart, cocoa beans); with none, nothing is replanted (Alfred's call, 2026-12-06). Creative pays nothing. Cane, cactus, bamboo, kelp and stems keep their base, so nothing to replant.
- **Mastery** 2,000 crops per +1 Capacity (500 gourds on the Cleaver), the compact-crop recipes and Demeter's Hoe at 8 cells are accepted.
- **Mushroom Hoe** recipe is a standalone piece.
- **XP values** follow the growth-time table above; berries give one Harvest per regrow.
- **Bloom limits** (2026-12-06): scan height ±2 blocks (`runes.bloom.height`), cap of 400 crops per click (`runes.bloom.max-blocks`), sugar cane and cactus grow up to 3 tall (`runes.bloom.max-height`). The golden carrot is skipped (it cannot be boosted).

## Golden carrot (2026-12-05, Alfred, ADR 0006)
A slow Custom crop that rewards big fields: Bloom-style speed effects make small fields enough for vanilla crops, so this one cannot be boosted.
- Planted by right-clicking the top of farmland with a **golden carrot** (vanilla item). Needs **Farming Level 20**; below, an action bar says so and the golden carrot is not used.
- It is a carrot block with a tag: it looks like carrots, with gold sparkles.
- Grows **×10 slower** than a carrot. **Bone meal does nothing** (and every future instant-growth effect must skip it).
- Harvest: **10 XP** (carrot ×10, the growth-time rule). Ripe: drops **2–4 golden carrots**; young: its golden carrot back.
- Numbers in `custom-blocks.golden_carrot` (config).
- Replant never replants a golden carrot (decided, Claude, small): it would come back as a plain carrot and lose its tag.

## Still to do
- Check the estimated XP values in game when the config table is built.

## Specialist: <crop> (built, issue #394)
- 12 Runes: `specialist_<crop>` for wheat, carrot, potato, beetroot, pumpkin, melon, nether_wart, sugar_cane, cactus, bamboo, cocoa, berries (sweet berry bush + glow berries). Common, Max Rank 3, Fit `HOE`, +10% chance of +1 drop per Rank (config `runes.specialist_crop`, `per-rank` 10, `max-rank` 3).
- Built on the Affinity hoe drop (`SpeedBonuses.registerAffinity`): same roll, same Stacking (above 100%, each full 100 is a guaranteed extra), and no speed on a hoe. Only a Harvest that gave full XP: young crop and bone-meal crop give nothing.
- Berries are a right-click Harvest, so `FarmingRunesModule.BerryListener` rolls them on `PlayerHarvestBlockEvent`. Breaking a berry bush by hand gives 0 XP, so `HoeAffinityListener` no longer gives it an extra drop either (Claude's call, small).

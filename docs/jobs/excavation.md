# Excavation — design (grilling session, 2026-11-29)

Work in progress. Terms are defined in `../../CONTEXT.md`. Every number lives in config and will be tuned by playtesting. Names are translated (English default + French).

**Excavation** (FR: **Excavation**) — the Job for everything a shovel mines, plus archaeology as a small bonus.

## Scope & XP rules (decided by Alfred, 2026-11-29)
- Excavation = every natural block of the vanilla shovel tag (`mineable/shovel`), no carve-outs. **The block decides the Job, not the tool.** Player-made blocks (farmland, dirt paths, placed blocks) give 0 through Block Tracking.
- Snow golem trails = 0 XP (tagged like placed blocks). Snow layers from snowfall: tiny XP, so farming them is pointless. Grass and mycelium that spread onto dirt stay natural (normal XP).
- **Archaeology is a minor bonus, never central**: the vanilla brush stays (no Rune Brushes). Brushing a suspicious block gives a lot of XP, as a way to progress faster. No mechanic, tool, Rune or Quest may require it.
- Account Rate: **0.7**.

## Job XP per block
| Block | XP |
|---|---|
| Snow layer (fallen) | 0.02 (snow golem trails are tagged placed: 0) |
| Dirt, coarse dirt, rooted dirt | 0.1 |
| Grass block | 0.3 |
| Sand, red sand, gravel, mud, snow block | 0.2 |
| Soul sand, soul soil, muddy mangrove roots | 0.2 |
| Podzol, mycelium | 0.4 |
| Clay | 3 |
| Suspicious sand / gravel, brushed | 25 (built: config `jobs.brush-xp`) |
| Suspicious sand / gravel, broken with a shovel | 0 |

**Brush XP (built, `BrushXpListener`)**: Paper has no brush-complete event. A right-click with a brush on a suspicious block is remembered (200 ticks). A check every 4 ticks pays `jobs.brush-xp` (25) once, when that block has turned into sand or gravel (what the game does when brushing ends). A block with any Block Tracking tag (placed, fluid-made) pays 0. A block set by `/setblock` or a structure has no tag, so it counts as natural: to test the placed case, place the suspicious block by hand. After the XP, it fires `JobActionEvent` like a block break: the Cache roll (`XP × 0.05%`, 1.25%) and Excavation Quests both count a brushed natural block.

## Finds (FR: Trouvailles)
- A Find is a rare custom item that can drop when the player digs a natural Excavation block. Each Find comes from certain blocks or places.
- Finds are the ingredients of Excavation gear recipes.
- A Find gives no extra Job XP and no Cache roll; the block gives its normal XP.
- A Find drops with a sound and a particle so the player notices it.
- Multi-block effects (Excavator, Sandworm, Tidecarver, Rift): every block gives full XP and counts for Mastery, but blocks broken by the effect (not the one the player broke) roll Finds at **×0.25**, so area digging does not flood the game with Finds.

| Find (EN / FR) | Rarity | Where | Chance per block |
|---|---|---|---|
| Ancient Bone / Os ancien | Common | dirt, gravel, anywhere | 1/200 |
| Seashell / Coquillage | Common | beach and ocean sand | 1/200 |
| Raw Nugget / Pépite brute | Uncommon | river gravel | 1/800 |
| Truffle / Truffe | Uncommon | podzol (taiga, dark forest) | 1/800 |
| Amber / Ambre | Rare | jungle dirt and podzol | 1/3,000 |
| Fulgurite | Rare | desert or badlands sand, **during a thunderstorm** | 1/3,000 |
| Frost Crystal / Cristal de givre | Rare | snow in frozen peaks | 1/3,000 |
| Fossil / Fossile | Rare | gravel or clay below Y 0 | 1/3,000 |
| Crystallized Soul / Âme cristallisée | Epic | soul sand and soul soil | 1/10,000 |

### Find engine (built)
- Config: `finds.area-multiplier` (0.25) and `finds.<id>.chance` (0 to 1), `blocks` (Material names), `biomes` (biome keys, empty = anywhere). Optional `thunderstorm: true` = drops only while the world has a thunderstorm. Optional `min-y` / `max-y` (block Y, both included) limit a Find by height. Built so far: Ancient Bone (`DIRT`, `GRAVEL`), Seashell (`SAND` in beach and ocean biomes), Raw Nugget (`GRAVEL` in `river`, `frozen_river`), Truffle (`PODZOL` in `taiga`, `snowy_taiga`, both old growth taigas, `dark_forest`), Amber (`DIRT`, `PODZOL` in the 3 jungle biomes), Frost Crystal (`SNOW_BLOCK`, `SNOW` in `frozen_peaks`), Fossil (`GRAVEL`, `CLAY`, `max-y: -1` = below Y 0), Fulgurite (`SAND`, `RED_SAND` in `desert`, `badlands`, `eroded_badlands`, `wooded_badlands`; thunderstorm only. Red sand counts as badlands) and Crystallized Soul (`SOUL_SAND`, `SOUL_SOIL`, any biome). The Rare ones are 1/3,000 (`0.000333`). The Uncommon ones (Raw Nugget, Truffle) are 1/800 (`0.00125`).
- **Pre-decided roll**: `FindRoll` decides from a stable hash of (world, x, y, z, Find id). No random number. Same natural block, same answer, so the Dowser's Shovel can peek. Every roll goes through `FindRoll.drops`.
- Chance used = base × `find_chance` multiplier × area multiplier. A block that drops at ×0.25 also drops at full chance.
- `find_chance` Effect (`FindChance.ID`): a percent that stacks (Stacking) from the tool, the worn armor and the player. 50 = ×1.5. The Prospector's Shovel binds it (config `traits.prospectors_shovel.find_chance_percent` = 50). The Prospector Rune binds it too (+15% per Rank, config `runes.prospector`); both add up.
- Creative breaks give no Find. Placed blocks and fluid-made blocks never roll. Blocks broken with `BreakCause.EFFECT` (through `MultiBreak`) use the area multiplier.
- Drop: the item with a sound (orb pickup) and a particle (end rod).
- Picking a Find up fires `FindPickupEvent` (player, Find id) for the Trove armor.

## Rune Caches from digging
Same rule as every gathering Job: drop chance per block = `XP × 0.05%` (dirt ≈ 1/6,700, clay 0.15%, brushed suspicious block 1.25%). Contents: 60% Excavation Runes, 40% general passive Runes.

**Built:** the drop is the shared `CacheDropListener` (Excavation Job Actions, including blocks broken by effects). The 60% comes from `rewards.job-bias`: a Rune with Job Excavation is an Excavation Rune. Today these are Specialist (dirt, sand, gravel, clay, snow), the shovel Affinities (Beach, Desert, Frozen Peaks, Soul Sand Valley) Tunnel and Great Dig. Prospector and Dig Dash join the pool when they are built: give them `CoreJobs.EXCAVATION` as Job. Test Runes never drop.

## Shovel base stats
Default by Harvest Tier, overridable per shovel. Damage follows vanilla shovels. Relics may exceed these.

| | Speed | Durability | Damage / attack speed |
|---|---|---|---|
| stone-tier | 4 | 131 | 3.5 / 1.0 |
| iron-tier | 6 | 250 | 4.5 / 1.0 |
| diamond-tier (Rare) | 8 | 1,561 | 5.5 / 1.0 |
| Epic / Legendary | 12 | 2,031 | 6.5 / 1.0 |

Built (config `tools.shovel-damage-by-tier`, `tools.epic-shovel-damage`, `tools.shovel-attack-speed`; speed and durability reuse `tools.speed-by-tier` and `tools.durability-by-tier`). Damage and attack speed are set on every shovel as item attributes.

First shovels (config `traits.flint_spade`, `traits.stone_spade`): Flint Spade = +15% chance of +1 drop (Fortune), 10% slower. Stone Spade = 15% faster, durability 100. Recipes (shovel shape, one head on top): Flint `F/S/S` (1 flint + 2 sticks), Stone `C/F/S` (1 cobblestone + 1 flint + 1 stick). Unlock: Excavation 2.

## Mastery
+1 Capacity every **5,000 natural blocks** dug with the shovel, up to +75% of base Capacity.

## Shovels
Players start with the vanilla wooden shovel (no Capacity). First Rune shovels unlock at Excavation Level 2. No Starter Recipe.

### Upgrade lines
```
STURDY       Flint Spade (C) ─► Ironbound (U) ─► Sapper's (E) ─► Telluric Spade (L, Blueprint)
SPEED        Stone Spade (C) ─► Copper (U) ─► Sirocco (R) ─► Excavator (E, digs 3×3)
PROSPECTING  Prospector's (U) ─► Panner's (R) ─► Dowser's (E) ─► Eldorado (L, Blueprint)   (Finds)
LANDS        Beach (U) + Amber (R) + Fulgurite (R) + Frost (R) + Soul (E) ─► Gaia's Shovel (L)
RELICS       Sandworm, Tidecarver
FUSED        Sandworm + Tidecarver ─► Rift
```
Like every craftable Legendary, the line's Legendary keeps the bonuses of the Traits it consumes, without their drawbacks.

### List (in progress)
| Lvl | Shovel (EN / FR) | Rarity | Tier | Capacity | Trait |
|---|---|---|---|---|---|
| 2 | Flint Spade / Bêche de silex | Common | stone | 3 | Chance of +1 drop · digs slower |
| 5 | Ironbound Shovel / Pelle cerclée de fer | Uncommon | iron | 6 +2 | Plain, very durable |
| 2 | Stone Spade / Bêche de pierre | Common | stone | 3 −1 | Faster · less durable |
| 4 | Copper Shovel / Pelle de cuivre | Uncommon | stone | 6 | Oxidation: faster at each stage; wax to lock it |
| 10 | Amber Shovel / Pelle d'ambre | Rare | diamond | 10 | Affinity: Jungle; poison immunity |
| 11 | Sirocco Shovel / Pelle du sirocco | Rare | diamond | 10 −2 | Momentum: faster per block in a row, resets after 2 s |
| 20 | Excavator / Excavatrice | Epic | diamond | 14 −3 | Digs 3×3 · slower, more durability use; sneaking digs one block |
| 6 | Beach Shovel / Pelle des plages | Uncommon | iron | 6 | Affinity: Beach; Dolphin's Grace in water |
| 8 | Prospector's Shovel / Pelle de prospecteur | Uncommon | iron | 6 | +50% Find chance (Trait name: "Finds more Finds" / "Trouve plus de Trouvailles") |
| 12 | Panner's Shovel / Pelle d'orpailleur | Rare | diamond | 10 | Gravel and sand have a chance to drop gold or iron nuggets (blocks broken by an effect like the Excavator roll at `finds.area-multiplier`, ×0.25) |
| 13 | Fulgurite Shovel / Pelle de fulgurite | Rare | diamond | 10 | Affinity: Desert + Badlands; lightning immunity, faster during thunderstorms |
| 14 | Frost Shovel / Pelle de givre | Rare | diamond | 10 | Affinity: Frozen Peaks; water freezes under your feet (Frost Walker) |
| 18 | Soul Shovel / Pelle des âmes | Epic | diamond | 14 | Affinity: Soul Sand Valley; fast and never slowed on soul sand and soul soil |
| 18 | Sapper's Shovel / Pelle de sapeur | Epic | diamond | 14 +3 | Nearly unbreakable · slow |
| 22 | Dowser's Shovel / Pelle du sourcier | Epic | diamond | 14 | Every 10 s, nearby blocks (8 blocks) that **will** drop a Find glow (Block Reveal); a block's Find roll is decided in advance so it can be shown |
| 22 (Blueprint) | Telluric Spade / Pelle tellurique | Legendary | diamond | 18 | Keeps Sturdy 95% (no slowness); 40% chance to triple a Find; +20% digging speed, always on; self-repairs under open sky in daylight |

| 18 | Gaia's Shovel / Pelle de Gaïa | Legendary | diamond | 18 | Affinity +25% everywhere (`traits.gaia_shovel.affinity`) + every extra of its 5 shovels, always on: Dolphin's Grace, poison immunity, lightning immunity, +30% in thunderstorms, Frost Walker, never slowed on soul sand (mirrors Worldpick and Yggdrasil). Level 18 = its last ingredient, the Soul Shovel. Grid `BAF / ELE / SMC` (B Beach, A Amber, F Fulgurite, C Frost, S Soul, L Legendary Core, E beacon, M emerald block). All 5 shovels are consumed. |
| Blueprint | Eldorado Shovel / Pelle de l'Eldorado | Legendary | diamond | 18 | Keeps the Dowser's glow, stronger (radius 12, every 5 s); gravel and sand drop gold or iron nuggets; +100% Find chance |

- Eldorado recipe: Dowser's Shovel + Legendary Core + 2 beacons + 2 netherite blocks + 3 Raw Nuggets (4 do not fit a 3×3 grid; same trim as the Soul Shovel). Grid `NBN` / `CDB` / `RRR`. Blueprint in desert pyramid chests (3% per chest, Excavation 20+, `structure-loot`).
- **Eldorado built** (`EldoradoShovelModule`, config `traits.eldorado_shovel`: `radius` 12, `interval_seconds` 5, `find_chance_percent` 100): the Dowser's glow with its own radius and scan interval (the `dowsing_interval` binding; a tool without it uses `traits.dowsers_shovel.interval_seconds`), `find_chance` +100%, and the Panner's nuggets (`traits.panners_shovel.nugget_chance_percent`). Test: `/rune give blueprint eldorado_shovel`.
- Telluric Spade Blueprint: guaranteed at Excavation Level 22 (mirrors Briseroc and Elder Axe).

### Relics
Only for players at Excavation Level 25+. Each also drops, ultra-rarely, from Legendary-tier Excavation Quests.

| Relic (EN / FR) | Trait | Source |
|---|---|---|
| Sandworm / Ver des sables | Right-click: digs a 3×3 tunnel 16 blocks ahead (shovel blocks only), drops go to the inventory; cooldown 20 s | Desert pyramid chests |
| Tidecarver / Taille-marée | Digs a radius-2 sphere of shovel blocks with no speed loss, underwater or not | Ocean ruin chests |

### Fused Relic
| Fused Relic (EN / FR) | Made from | Trait |
|---|---|---|
| Rift / Faille | Sandworm + Tidecarver + extreme materials (no Blueprint) | Radius-2 sphere with no speed loss + right-click: 5×5 tunnel 24 blocks ahead; drops go to the inventory |

Full XP and a Cache roll on every block. Sneaking digs one block (decision #310).

**Rift built** (`SandwormListener`, `SphereDigListener`; config `traits.rift`: `length` 24, `cooldown_seconds` 20): Legendary, diamond tier shovel. It has the Tidecarver sphere (radius `traits.tidecarver.radius`) and speed (`no_water_penalty`), and the Sandworm right-click tunnel made 5×5 and 24 blocks long. Same rules as the Sandworm (strongest axis, shovel blocks only, `MultiBreak`, drops to the inventory, no pathing on click). Recipe: Excavation 25, no Blueprint, 3×3 grid: Sandworm + Tidecarver + 2 Legendary Cores + 2 netherite blocks + 1 beacon + 1 heavy core + 1 enchanted golden apple (the 4 netherite blocks and 2 beacons do not fit the grid; decided, same as the Woodcutting Fused Relics). Test: `/rune give rift`.

**Tidecarver built** (config `traits.tidecarver.radius` = 2; `structure-loot`): Legendary diamond-tier shovel. Ocean ruin chests (small 1%, big 2% per chest) and Legendary Excavation Quests (2%), Excavation 25+. No speed loss underwater is the `no_water_penalty` Trait. The ×0.25 Find roll for extra blocks waits for the Finds system (not built yet).

**Sandworm (built, `SandwormListener`)**: Legendary, diamond tier, `ToolKind.SHOVEL`, no Capacity modifier. Right-click (air or block, not while sneaking) digs a 3×3 tunnel `traits.sandworm.length` (16) blocks long, cooldown `traits.sandworm.cooldown_seconds` (20). It runs along the strongest axis of the look; a level tunnel is centered one block above the feet (head height is opened too), an up tunnel starts above the head, a down tunnel under the feet. Only `mineable/shovel` blocks are taken (bedrock never). Blocks go through `MultiBreak`: full XP, Cache roll, Mastery, tool wear, Finds at ×0.25. Drops go to the inventory (what does not fit stays on the ground). The right-click never paths a block, even on cooldown. Found in desert pyramid chests (2% per chest, Excavation 25+) and, ultra-rarely, Legendary Excavation Quests (1%, table `rune:quests/excavation`; no Excavation Quests exist yet). Test: `/rune give sandworm`, `/rune debug loot-chest chests/desert_pyramid`.

**Ironbound Shovel (built, config `traits.ironbound_shovel.durability` = 500)**: Uncommon, iron tier, Capacity 6 +2 (8), plain Trait, 500 durability (iron default 250). Excavation 5. Recipe is an Upgrade (it keeps the Flint Spade's Runes), grid `III` / `HS ` (3 iron ingots, Reinforced Handle, Flint Spade).

**Amber Shovel (built, `AmberShovelModule`; poison listener in `gameplay.excavation`)**: Rare, diamond tier, Capacity 10. Trait: Affinity Jungle (same value as an Affinity Rune at Rank 1, `runes.speed.affinity.per-rank` in `config.yml`) and poison immunity (`poison_immunity` binding): while it is in the main hand and not Broken, Poison cannot be applied and Poison already on the player is removed (checked every 10 ticks). Excavation 10. Grid `AAA` / `LGL` / ` D ` (3 Ambers, 2 jungle logs, Gem Setting, diamond).

**Frost Shovel (built, `FrostShovelModule`; walker in `gameplay.excavation.FrostWalkerListener`)**: Rare, diamond tier, Capacity 10. Trait: Affinity Frozen Peaks (same value as an Affinity Rune at Rank 1, `runes.speed.affinity.per-rank`) and Frost Walker: while it is in the main hand and not Broken, still water under your feet (radius `traits.frost_shovel.radius` = 2) turns into frosted ice, which melts by itself. Sneaking and flying do not freeze. Excavation 14. Grid `FFF` / `PGP` / ` D ` (3 Frost Crystals, 2 packed ice, Gem Setting, diamond).

**Panner's Shovel (built, config `traits.panners_shovel.nugget_chance_percent` = 3)**: Rare, diamond tier, Capacity 10. Trait "Gold Panning" / "Orpaillage": breaking natural gravel, sand or red sand has a 3% chance to drop a gold or iron nugget (50/50). The `nugget_chance` Effect stacks like any other (above 100% gives several). Placed and fluid-made blocks and creative breaks give nothing. Area breaks (Effect breaks like the Excavator) roll at `finds.area-multiplier` (×0.25), like Finds. Excavation 12. Recipe is an Upgrade (it keeps the Prospector's Shovel's Runes), grid `NNN` / `PDG` (3 Raw Nuggets, Prospector's Shovel, diamond, Gem Setting).

**Dowser's Shovel (built, `DowsersShovelModule`, config `traits.dowsers_shovel`: `radius` 8, `interval_seconds` 10, `glow_seconds` 10)**: Epic, diamond tier, Capacity 14. Trait "Dowsing" / "Sourcellerie": every 10 s, natural blocks within 8 blocks (a sphere around the player) that **will** drop a Find glow, through Block Reveal (`OreRevealEvent`; the outline goes away when the block is mined, no duplicates). It peeks at `FindRoll` with the chance a normal dig uses (base × `find_chance` × 1, thunderstorm rule included), so exactly the glowing blocks drop a Find. Placed and fluid-made blocks never glow. Works while the shovel is in the main hand and not Broken. Excavation 22. Recipe is an Upgrade (it keeps the Panner's Shovel's Runes), grid `FFF` / `PLD` / ` D ` (3 Fossils, Panner's Shovel, Echo Lens, 2 diamond blocks; the grid is proposed).

**Beach Shovel (built)**: Uncommon, iron tier, Capacity 6. Excavation 6. Affinity: Beach (same value as an Affinity Rune at Rank 1, `runes.speed.affinity.per-rank`) and Dolphin's Grace in water (the `water_stride` Trait: water does not slow swimming; same Trait as the Mangrove Axe). Both work while the shovel is in the main hand. Grid (Claude's layout): `SNS` / `SES` / `EH ` (S = sand, N = nautilus shell, E = Seashell, H = Reinforced Handle).

**Fulgurite Shovel (built, `FulguriteShovelModule`, config `traits.fulgurite_shovel.thunder_percent` = 30)**: Rare, diamond tier, Capacity 10, Excavation 13. Trait: the Affinity: Desert effect (Desert + Badlands Place, Rank 1 value), **lightning immunity** (no lightning damage and no fire while it is in the main hand and not Broken) and **+30% digging speed while the world has a thunderstorm**. Recipe grid `FFF` / `RDR` / ` G ` (3 Fulgurites, 2 lightning rods, 1 diamond, Gem Setting).

**Soul Shovel (built, `SoulShovelModule`, `SoulStrideTask`)**: Epic, diamond tier, Capacity 14. Trait: Affinity Soul Sand Valley (Rank 1 value, `runes.speed.affinity.per-rank`) and **never slowed on soul sand and soul soil** (`soul_stride` binding: while it is in the main hand and not Broken, standing on soul sand or soul soil sets movement efficiency to 1, checked every 2 ticks). Excavation 18. Grid `SSS` / `PUP` / `DUD` (3 Crystallized Souls, 2 Abyssal Plates, 2 soul sand, 2 diamond blocks; the recipe says 4 soul sand but 11 items do not fit 9 cells, same trim as the Rift).

**Sapper's Shovel (built, config `traits.sappers_shovel`)**: Epic, diamond tier, Capacity 14 +3 (17). Trait: Sturdy 95% (`sturdy_percent`, nearly unbreakable) and 20% slower (`slower_percent`), same numbers as the Heartwood Axe. Excavation 18. Recipe is an Upgrade (it keeps the Ironbound Shovel's Runes), grid `DPD` / `TSP` (2 diamond blocks, 2 Abyssal Plates, totem of undying, Ironbound Shovel).

**Telluric Spade (built, `TelluricSpadeModule`, `SkyRepair`, `FindDropListener`; config `traits.telluric_spade`)**: Legendary, diamond tier, Capacity 18. Trait: the Sapper's Sturdy 95% (no slowness), `triple_find_percent` 40 (a Find drops as a stack of 3; one roll per Find, one Trove charge), `speed` 20 (+20% digging, always on), `repair_per_second` 2 (once a second while held, unbroken, in daylight of a day-cycle world, no thunderstorm, nothing above the head; leaves count as cover). Blueprint given at Excavation Level 22 (`blueprints.milestones.excavation`). Recipe (Upgrade, keeps the Sapper's Shovel's Runes), grid `NBN` / `CSB` / ` H ` (2 netherite blocks, 2 beacons, Legendary Core, Sapper's Shovel, heart of the sea). Test: `/rune give blueprint telluric_spade`.

**Sirocco Shovel (built, config `tools.momentum`, shared with the Redstone Pickaxe and Breeze Axe)**: Rare, diamond tier, Capacity 10 −2 (8). Haste rises +5% per block in a row (any block), up to +50% at 10 blocks; 2 s without a break resets it. Excavation 11. Recipe is an Upgrade (it keeps the Copper Shovel's Runes), grid `BBB` / `DSG` (3 breeze rods, diamond, Copper Shovel, Gem Setting).

### Shovel recipes
Components are shared with every Job (see `mining.md`).

| Shovel | Recipe |
|---|---|
| Flint Spade | 1 flint + 2 sticks |
| Stone Spade | 1 cobblestone + 1 flint + 1 stick |
| Copper | Stone Spade + 3 copper ingots + Reinforced Handle |
| Ironbound | Flint Spade + 3 iron ingots + Reinforced Handle |
| Beach | 4 sand + 2 Seashells + 1 nautilus shell + Reinforced Handle |
| Prospector's | 3 Ancient Bones + 2 gravel + 1 iron ingot + Reinforced Handle (Excavation 8; grid: bones on top, gravel-iron-gravel, handle at the bottom) |
| Amber | 3 Ambers + 2 jungle logs + 1 diamond + Gem Setting |
| Fulgurite | 3 Fulgurites + 2 lightning rods + 1 diamond + Gem Setting |
| Frost | 3 Frost Crystals + 2 packed ice + 1 diamond + Gem Setting |
| Panner's | Prospector's + 3 Raw Nuggets + 1 diamond + Gem Setting |
| Sirocco | Copper + 3 breeze rods + 1 diamond + Gem Setting |
| Sapper's | Ironbound + 2 Abyssal Plates + 2 diamond blocks + 1 totem of undying |
| Soul | 3 Crystallized Souls + 4 soul sand + 2 Abyssal Plates + 2 diamond blocks (built with 2 soul sand: 4 do not fit a 3×3 grid) |
| Excavator | Sirocco + 2 Abyssal Plates + 1 sticky piston + 2 diamond blocks |
| Dowser's | Panner's + 3 Fossils + Echo Lens + 2 diamond blocks |
| Gaia's | Beach + Amber + Fulgurite + Frost + Soul + Legendary Core + 2 beacons + 1 emerald block |
| Telluric (Blueprint) | Sapper's + Legendary Core + 2 beacons + 2 netherite blocks + 1 heart of the sea |
| Eldorado (Blueprint) | Dowser's + Legendary Core + 2 beacons + 2 netherite blocks + 4 Raw Nuggets |
| Rift (Fused) | Sandworm + Tidecarver + 2 Legendary Cores + 2 netherite blocks + 1 beacon + 1 heavy core + 1 enchanted golden apple (a 3×3 grid has 9 cells) |

## Excavation Runes
Generic Runes already fit shovels: Haste, Sturdy, Fortune, Magnet, Smelt, Cache Hunter, Silk Touch. No archaeology Rune (it is only a bonus).

| Rune (EN / FR) | Rarity | Max Rank | Per Rank | Fits |
|---|---|---|---|---|
| Specialist: <block> / Spécialiste : <bloc> | Common | 3 | +20% speed on one block (dirt, sand, gravel, clay, snow…) | shovel |
| Affinity: <place> | Uncommon | 3 | +10% speed in one place (Beach, Desert, Jungle, Frozen Peaks…) | pickaxe, axe, shovel |
| Prospector / Prospecteur | Uncommon | 3 | +15% Find chance | shovel |
| Dig Dash / Bond fouisseur *(Active)* | Rare | 3 | Dash to the shovel block you look at, range 8/12/16, cooldown 20 s | shovel |
| Tunnel / Galerie | Epic | 3 | Digs 1×2, 2×2, 3×3 | shovel |
| Great Dig / Grand creusement *(Active)* | Legendary | 3 | Digs a sphere of radius 2 / 3 / 4, cooldown 45 → 15 s | shovel |

**Dig Dash (built, `DigDashModule`, `runes.dig_dash`)**: Rare, Max Rank 3, shovel, Job Excavation. Like Ore Dash: one ray trace, so it dashes to the shovel block the player looks at (not the nearest visible one), range 8 / 12 / 16, cooldown 20 s at every Rank. Not looking at a shovel block in range: a message and no cooldown. Sneaking does nothing (the shared Active Rune right-click rule).

**Prospector (built, `ProspectorRuneModule`, `runes.prospector`)**: Uncommon, Max Rank 3, shovel. +15 / 30 / 45% Find chance, added to the Prospector's Shovel Trait (50 + 45 = ×1.95 at Rank 3).

**Specialist: <block> (built, `ExcavationRunesModule`)**: 5 Runes (dirt, sand, gravel, clay, snow), same numbers as Specialist: <ore> (`runes.speed.specialist`). Dirt covers dirt, grass block, coarse dirt, podzol, rooted dirt and mycelium; sand covers sand and red sand; snow covers snow layers and snow blocks.

Affinity (decided, #332): every Affinity Rune fits shovels too. New Places: **Beach** (beach, snowy beach), **Desert** (desert + the badlands biomes), **Frozen Peaks**, **Soul Sand Valley**. Their Affinity fits shovels only.

**Excavator built** (`ExcavatorModule`, config `traits.excavator`): Epic diamond-tier shovel, Capacity 14 −3 = 11. It has a built-in Tunnel at Rank 3, so the 3×3 square, "sneaking digs one block" and the ×0.25 Find roll on extra blocks all come from `TunnelListener`. 20% slower (`slower_percent`); every block of the 3×3 wears the tool (the extra durability use). Recipe (Excavation 20, an Upgrade, Runes carry over): grid `DPD` / `SKP` (D diamond block, P Abyssal Plate, S sticky piston, K Sirocco Shovel). Test: `/rune give excavator`.

**Tunnel (built, `TunnelListener`, `runes.tunnel`)**: the dug block plus its neighbours in the plane of the dug face, seen by the player facing the wall. Rank 1 (1×2): the block above. Rank 2 (2×2): above, right, and above-right. Rank 3 (3×3): the 8 blocks around. Digging a floor or ceiling uses the player's facing as "up". Only `mineable/shovel` blocks (never bedrock); sneaking digs one block; only the player's own tool break starts it. Blocks go through `MultiBreak` (full XP, Mastery, tool wear, Finds at ×0.25). The shapes (right/above, not centered for Rank 1-2) are decided here and can be tuned.

**Great Dig (built, `GreatDigModule`, `runes.great_dig`)**: right-click digs a sphere (every block with x²+y²+z² ≤ r²) of radius 2 / 3 / 4 around the block the player looks at (any solid block, reach 6, config). Cooldown 90 / 60 / 30 s. Only `mineable/shovel` blocks (never bedrock). No block in reach: an action bar message and no cooldown. A target with no shovel blocks around it still starts the cooldown (kept on purpose). Blocks go through `MultiBreak` (full XP, Mastery, tool wear, Cache roll, Finds at ×0.25), nearest first. Sneaking = plain tool (no skill). Reach and the sphere test are decided here and can be tuned.

Tunnel and Great Dig follow "sneaking mines one block" and the ×0.25 Find roll for area blocks.

## Excavation armor ("Trove")
**Trove** (FR: **Trésor**; renamed from "Vein" on Alfred's request: Vein sounds like Mining): each Find picked up adds one charge, max 10; all charges reset after 60 s without a Find (longer than Rhythm because Finds are rare). Each piece's Trait scales from 0% (no charge) to 100% (10 charges). Protection follows vanilla by Rarity, overridable. Capacity fixed (no Mastery). Only a Find that comes from a dig (the dropped item is tagged `rune:find_natural`) gives a charge. A Find thrown by any player (so two players cannot pass one back and forth), a Find the player dropped, got back from their own death drop, or got out of a dispenser or dropper gives none (no drop-and-pickup loop). The English name is a working name.

Unlock levels: Common 3, Uncommon 7, Rare 12, Epic 18, Legendary by Blueprint.

**Built so far (#359): the Trove mechanic and the four Common pieces.**
- Code: `gameplay.finds.Trove` (charges, 60 s reset, in memory), `TroveListener` (one charge per `FindPickupEvent`), `TroveScale` (`trove` Scale), `TroveArmorListener` (effects), `TroveChangeEvent`. Items in `content.items.ExcavationArmorModule`, recipes in `content.crafting.ExcavationArmorCraftingModule`, action bar in `visuals.feedback.TroveFeedback` (shown only while wearing Trove gear).
- Config `armor.trove`: `max-charges` 10, `reset-seconds` 60, and per Trait the value at full charges by Rarity (`dig-speed`, `damage-reduction`, `move-speed`, `jump`, `fall-reduction`). Common starting values: 15% digging speed (shovel blocks), 8% less damage, 8% move speed, 10% jump, 20% less fall damage. Higher Rarities are filled in config for later tickets.
- Common recipes (Excavation 3, no Find, small decision): Cap `LFL`/`L L` (4 leather + 1 flint); Vest `L L`/`CLC`/`LLL` (6 leather + 2 clay balls); Trousers `LLL`/`L L`/`S S` (5 leather + 2 string); Boots `L L`/`L L`/`F F` (4 leather + 2 flint).
- **Uncommon (#360):** Delver's Hood, Jerkin, Leggings, Boots, unlocked at Excavation 7. Each is an Upgrade, one row `CFR` (small decision): the Common piece + a Find + a Reinforced Lining. Finds: Ancient Bone (Hood), Truffle (Jerkin), Raw Nugget (Leggings), Seashell (Boots). Trait numbers: `armor.trove` Uncommon column.
- **Rare (#361):** Geologist's Helm, Cuirass, Leggings, Boots, unlocked at Excavation 12. Each is an Upgrade, one row `CFG` (small decision): the Uncommon piece + a Find + a Gem Setting. Finds: Amber (Helm), Fulgurite (Cuirass), Frost Crystal (Leggings), Fossil (Boots). Trait numbers: `armor.trove` Rare column.
- **Epic (#362):** Telluric Helm, Cuirass, Leggings, Boots, unlocked at Excavation 18. Each is an Upgrade, grid `XCX` / `P  ` (small decision): the Rare piece (C) + an Abyssal Plate (P) + 2 diamond blocks (X). No Find. Trait numbers: `armor.trove` Epic column.
- Armor protection and Capacity follow `armor.*` by Rarity (leather for Common).

| Slot | Trait | Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|---|---|
| Helmet | Digging speed | Digger's Cap / Casque de terrassier | Delver's Hood / Capuche de fouilleur | Geologist's Helm / Heaume de géologue | Telluric Helm / Heaume tellurique | Crown of the Deep Earth / Couronne des Profondeurs de la Terre |
| Chestplate | Damage reduction | Digger's Vest / Veste de terrassier | Delver's Jerkin / Gilet de fouilleur | Geologist's Cuirass / Cuirasse de géologue | Telluric Cuirass / Cuirasse tellurique | Heart of the Earth / Cœur de la Terre |
| Leggings | Move speed | Digger's Trousers / Pantalon de terrassier | Delver's Leggings / Jambières de fouilleur | Geologist's Leggings / Jambières de géologue | Telluric Leggings / Jambières telluriques | Dune Stride / Foulée des Dunes |
| Boots | Jump height + less fall damage | Digger's Boots / Bottes de terrassier | Delver's Boots / Bottes de fouilleur | Geologist's Boots / Bottes de géologue | Telluric Boots / Bottes telluriques | Sand Step / Pas du Sable |

Armor recipes: each piece above Common consumes the previous one (Upgrade). Uncommon adds a Reinforced Lining, Rare a Gem Setting, Epic an Abyssal Plate + 2 diamond blocks, Legendary a Legendary Core + 2 netherite blocks, plus one Find per piece. Finds per piece: Uncommon = Ancient Bone (helmet), Truffle (chestplate), Raw Nugget (leggings), Seashell (boots); Rare = Amber (helmet), Fulgurite (chestplate), Frost Crystal (leggings), Fossil (boots). Epic uses no Find. Legendary uses one Find per piece (decided by Alfred in #363): Fossil (helmet), Crystallized Soul (chestplate), Fulgurite (leggings), Seashell (boots; Find choice is a small decision).

**Legendary (#363):** Crown of the Deep Earth, Heart of the Earth, Dune Stride, Sand Step (ids `crown_of_the_deep_earth`, `heart_of_the_earth`, `dune_stride`, `sand_step`; same ids as their Blueprints and recipes). Each is a Blueprint recipe, grid `NPN` / `CF ` (small decision): the Epic piece (P) + a Legendary Core (C) + 2 netherite blocks (N) + its Find (F). Trait numbers: `armor.trove` Legendary column (70% / 25% / 25% / 35% and 80%). Sources: Crown = desert pyramid chests (3%, Excavation 20+), Sand Step = ocean ruin chests (small 2%, big 4%, Excavation 20+), Heart = guaranteed Excavation 30 (config `blueprints.milestones`, also given on join to players already past 30), Dune Stride = Legendary-tier Excavation Quests (2%, config `structure-loot`, table `rune:quests/excavation`, Excavation 25+; #365).

### Legendary armor Blueprints
| Piece | Blueprint source |
|---|---|
| Crown of the Deep Earth | Desert pyramid chests (Excavation 20+) |
| Heart of the Earth | Guaranteed at Excavation Level 30 |
| Dune Stride | Legendary-tier Excavation Quest reward, 2% (Excavation 25+) |
| Sand Step | Ocean ruin chests |

## Excavation Quests
Quest Types at launch (the Tier multiplies the objective, see `design-decisions.md`):

| Type | Example |
|---|---|
| Collect | "Dig 200 sand" |
| Place | "Dig 100 blocks in a Desert" |
| Variety | "Dig 6 different block types" |
| Tool | "Dig 300 blocks with a Copper Shovel" |

**Built (`ExcavationQuestsModule`, ids `dig_collect`, `dig_place`, `dig_variety`, `dig_tool`).** Base sizes 200 / 100 / 6 / 300. Collect counts sand and red sand. Place counts the Desert Place (desert + badlands biomes): the dug block OR the player must be inside it (same rule as Mining). Variety counts each block type once per Quest. Tool counts the Copper Shovel. Only natural blocks count (full Excavation XP), like every block Quest.

No archaeology Quest (it is only a bonus) and no Find Quest. Later: Challenge ("without leaving the desert"). Legendary-tier Excavation Quests can, ultra-rarely, reward Relics and the Dune Stride Blueprint.

## Open points
- None left from the grilling session; numbers are starting values for playtests. English name of the armor charge (Trove) is a working name.

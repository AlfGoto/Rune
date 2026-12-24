# Archery weapons: how each one works

Part of `../combat-archery.md`. Numbers live in config. Levels, stats and recipes: the table there.

## Common and Uncommon Archery weapons

- `content.items.ArcheryWeaponsModule`. Numbers: `config/traits.yml` (`hunters_bow`, `recurve_bow`, `iron_crossbow`).
- **Hunter's Bow** (Common, Archery 2): +10% damage (Trait binding on `damage`, multiplies with the Damage Rune) and built-in **Infinity 25%** (Trait binding on `infinity`, adds to the Infinity Rune, clamped to 100%).
- **Recurve Bow** (Uncommon, Archery 5): +15% Attack Speed (binding on `attack_speed`) and built-in Infinity 40%.
- **Iron Crossbow** (Uncommon, Archery 6): 500 durability, Capacity +2. No other Trait.
- **Grids (small decision):** Hunter's Bow `.SX/SFX/.SX` (3 sticks, 3 string, 1 flint); Recurve Bow `II/BH` (2 iron ingots, Hunter's Bow, Reinforced Handle); Iron Crossbow `III/CH.` (3 iron ingots, vanilla crossbow, Reinforced Handle). The two Upgrades keep the Runes.
- **Textures:** Hunter's Bow and Recurve Bow use their pack textures. The Iron Crossbow uses its pack textures (6 frames).

## Rare Archery weapons

- `content.items.RareArcheryWeaponsModule`. Numbers: `config/traits.yml` (`longbow`, `repeater`, `scoped_bow`). Recipes (small decision grids): Longbow `DD/BG` (2 diamonds, Recurve Bow, Gem Setting), Repeater `RRD/CG.` (2 redstone blocks, diamond, Iron Crossbow, Gem Setting), Scoped Bow `XXX/LSG` (3 string, Echo Lens, spyglass, Gem Setting). Archery 11 / 13 / 14.
- **Longbow:** +25% damage (damage %), arrows +50% speed (effect `arrow_speed`, `ArrowSpeedListener`, applied before Multishot copies the arrow), −15% Attack Speed (a negative `attack_speed` binding; `AttackSpeed` slows the draw), built-in Infinity 55%. Damage does not depend on the speed (Rune bows set it). The Trait text does not list Infinity (two-line limit); the Infinity is built in like the other bows.
- **Repeater:** one reload loads 3 bolts (effect `repeater_bolts`, `RepeaterListener`). The reload uses one arrow (Infinity rolls on it as usual). The extra bolts are counted on the crossbow item (PDC, survives a relog); after each shot the next bolt is loaded back one tick later (the server empties the crossbow after the shot event). The 2nd and 3rd bolts are free and cannot be picked up. Firework rockets work the same way: see `combat-archery/repeater-fireworks.md`. Swapping the Repeater away from the hand mid-way keeps the extra bolts only while the same item stays in that slot.
- **Scoped Bow:** while drawing (main hand), the view zooms and the aimed mob (`Mob`, not an `IgnoredMobs` prop, first thing on the line, so a wall blocks it) glows up to 64 blocks, for that player only (`ScopeListener`, `PrivateDisplays`). Small decisions: the glow is a glowing block display the size of the mob (gold outline, seen through walls), moved to the mob every 2 ticks; the zoom is a movement-speed slow layer of 60% while drawing (`AttributeLayers`, the client narrows its view with the speed), so the player also walks slower while aiming. Everything ends when the draw stops, on quit and on plugin stop.
- **Textures:** Longbow and Scoped Bow use their pack textures (with the 3 pulling frames). The Repeater uses its pack textures (6 frames).

## Epic Archery weapons

- both Epic, in `content.items.EpicArcheryWeaponsModule`. Archery 19 / 20. Numbers: `config/traits.yml` (`siege_crossbow`, `storm_bow`). Recipes are Upgrades (the Runes carry over), grids are small decisions: Siege Crossbow `BWB/P.P` (2 diamond blocks, Repeater, 2 Abyssal Plates), Storm Bow `BLB/PWP` (2 diamond blocks, lightning rod, 2 Abyssal Plates, Longbow).
- **Siege Crossbow:** its bolts have the vanilla pierce level **127** (effect `pierce`, `gameplay.weapons.Piercing`, `PierceListener`). Multishot's bolts and a bow turret's bolts pierce too.
  - With Homing, a bolt bends to its first mob, then flies straight on (it never turns back).
  - One bolt per reload (it does not keep the Repeater's 3 bolts).
- **Storm Bow:** effect `arrow_lightning` (**15%**, `ArrowLightningListener`), built-in Infinity 70%. Each arrow (Multishot's and a bow turret's too) rolls once where it lands, block or mob.
  - Small decisions: the strike deals **6 HP** to the mob hit and to hostile mobs within **2 blocks**. Never players, Allays, or passive mobs the arrow did not hit. A turret arrow's strike only hurts hostile mobs.
  - No real bolt (no fire, no converted mobs): the Storm armor look (`storm_strike`).
  - The damage is dealt like a laser shot (arrow type, caused by the player): a kill gives Archery XP, Wither works on it.
- **Textures:** Storm Bow uses its pack texture. The Siege Crossbow uses its pack textures (6 frames).

## Legendary Archery weapons

- `content.items.LegendaryArcheryWeaponsModule`. Both unlocked by their Blueprint. Recipes are Upgrades (the Runes carry over), grid (small decision) `NBN/LWB`: 2 netherite blocks, beacon x2, Legendary Core, previous weapon.
- **Skypiercer** (Upgrade of Storm Bow): +25% damage, +15% Attack Speed, arrows +50% speed, 15% lightning, built-in Infinity 100%, arrows never fall. Numbers: `config/traits.yml` (`skypiercer`). The lightning radius and damage are the Storm Bow's.
  - **Arrows never fall** (effect `arrow_no_gravity`, `gameplay.weapons.FlatArrows`): Multishot's arrows and a bow turret's too. Small decisions: an arrow still flying after **10 s** (`traits.arrow_no_gravity.flight_seconds`) is removed; gravity comes back when it lands.
  - The Trait text only lists the lightning and the arrows (two-line limit).
- **Starfall Wand** (Upgrade of Archmage Wand): a normal wand, gold laser, 8 damage, 2.0 shots per second, range 200.
- **Blueprints** (`config/blueprints.yml`): Skypiercer = `chests/pillager_outpost` 3%; Starfall Wand = `rune:quests/archery` 2% (Legendary Archery Quests, so in practice Archery 25). Both need Archery 20.
- **Textures:** pack textures; the Blueprint drawings are made from them.

## Archery Relics

- both Legendary, no recipe (`content.items.ArcheryRelicsModule`). Numbers: `config/traits.yml` (`phoenix_bow`, `ghast_wand`).
- **Phoenix Bow:** an arrow shot from the main hand carries a mark. Where it lands (block or mob), every mob within **3 blocks** burns **4 s** (`PhoenixBurstListener`). No fire block is placed, so blocks never burn. Multishot copies carry the mark. Look (fire zone): a flame puff + sound (`phoenix_burst`), then **4 rings** (`ring_count`) grow to the full radius, **3 ticks** apart (`ring_interval_ticks`, about 0.5 s, `phoenix_ring`); while the mobs burn, a few embers rise **every 10 ticks** (`ember_interval_ticks`, `phoenix_embers`). Numbers in `traits.phoenix_bow`. Delayed steps use `runTaskLater` (a few per arrow, no repeating task).
- **Ghast Wand:** a normal wand (`WandListener` fires the laser, range **100**). `GhastFireballListener` counts the laser shots per player; **every 3rd** also throws a ghast fireball (power 1, not incendiary). The explosion never breaks a block and never hurts the thrower.
- **Loot (`config/blueprints.yml`):** Phoenix Bow = the 4 Bastion chests (1% each, Archery 25); Ghast Wand = Nether Fortress chests (`chests/nether_bridge`, 1%, Archery 25); both 2% from Legendary Archery Quests (`rune:quests/archery`).
- **Relic particles:** `RelicLooks.PHOENIX_BOW` (embers, rare lava) and `GHAST_WAND` (soul fire, rare smoke).
- **Textures:** Phoenix Bow and Ghast Wand use their pack textures, both animated like every Relic (6 frames, frametime 5). The Phoenix Bow idle texture and its 3 pulling frames are each animated (flames run along the bow); the Ghast Wand's tear glows and its tentacles sway. Validated by Alfred on the canvas board "Archery Relics", 2026-12-21. The PNGs are copied as validated; their generator is not in `tools/texture-gen/` yet.
- **Stats:** from the Rarity tables (`tools.yml`), so the Ghast Wand shoots 2.0 per second (Legendary wand).
- **Sunfire** (Fused, `content.items.SunfireModule`): a Legendary **wand** (never a bow) with both Traits. The laser has range **100** (`traits.sunfire.range`). The Phoenix burst (same numbers, same listener) is **one where each beam lands**: the first mob it hits, else where it stops (`WandShotEvent`). Beams that land within 1 block of each other burst once (Multishot: [wand-multishot.md](wand-multishot.md)). **Every 3rd shot** also throws a ghast fireball (`GhastFireballListener`, same rules as the Ghast Wand). **10 · 1.5** = the Legendary wand (8 · 2.0) with +25% damage and −25% Attack Speed (`damage_percent`, `attack_speed_penalty`). Recipe (Archery 25, small decision): `NBN / PCG / BC_` = Phoenix Bow + Ghast Wand + 2 Legendary Cores + 2 netherite blocks + 2 beacons. Particles: `RelicLooks.SUNFIRE` (flames, rare soul fire). Texture: the pack's `sunfire` wand (no animation yet, see "Still to draw").

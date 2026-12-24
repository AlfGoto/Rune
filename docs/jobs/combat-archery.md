# Combat and Archery — design (grilling with Alfred, 2026-12-20)

Two Jobs designed together: they share Runes and mechanics but play differently. Terms are in `../../CONTEXT.md`. Every number lives in config and is tuned by playtests.

## Files (read only the one you need)

| Topic | File in `combat-archery/` |
|---|---|
| Damage, Smite, Attack Speed, Wither, Fire Aspect, Infinity | `runes.md` |
| How each weapon works (Traits, grids, Relics) | `combat-weapons.md`, `archery-weapons.md`, `trident.md` |
| Laser Rune, wands | `laser-and-wands.md` |
| Multishot, Boomerang | `multishot-and-boomerang.md`, `multishot-cone.md` |
| Homing | `homing.md` |
| Arrow Rain | `arrow-rain.md` |
| Turret | `turret.md`, `turret-laser.md`, `turret-fireworks.md` |
| Blade Orbit | `blade-orbit.md` |
| Allay Squire, Marksman, Medic | `allay-runes.md` |
| Flying Sword | `flying-sword.md` |
| Weapon copies, hits, kills, loot | `weapon-copy-effects.md`, `every-hit-counts.md`, `rune-kills.md`, `kill-loot.md` |
| Firework rockets | `crossbow-fireworks.md`, `crossbow-off-hand-rockets.md`, `repeater-fireworks.md`, `fireworks-multishot-homing.md` |
| Textures | `textures.md` |
| Sword Arrow (postponed, do not build) | `sword-arrow.md` |

## Weapon families

| Family | Weapons | Job |
|---|---|---|
| Sword-like | sword, dagger (×2 Attack Speed, 45% damage, faster move speed while held), axe (the Woodcutting axes: slower, more damage), trident (thrown too: `combat-archery/trident.md`) | Combat |
| Bow-like | bow, crossbow, wand (laser by default) | Archery |

- **A Rune that fits one weapon of a family fits all of them.** Damage, Attack Speed, Wither, Fire Aspect and Turret fit both families. Smite and Bane of Arthropods are sword-like only (for now). Multishot is bow-like; it also fits what Boomerang fits (pickaxe, axe, shovel, sword-like), where it only works with Boomerang.
- Kill rule (unchanged): the weapon decides the Job. Sword-like kill → Combat, bow-like kill → Archery. A Wither wound kill counts for the family of the weapon that made the wound (not the item in hand).
- The vanilla bow and crossbow stay usable (the starting weapons, like the wooden pickaxe: no Capacity). The wooden sword too. The **shield stays vanilla**.

## Decisions

- **Q1. Names.** "Sword" and "Bow" are the existing **Combat** and **Archery** Jobs.
- **Q6. Active Runes on a bow-like weapon fire with sneak + right-click** (right-click alone draws the bow). The one exception to "sneaking = plain tool". `Triggers.onInteract`: a bow or crossbow in the main hand fires `RuneClickEvent` only while sneaking; plain right-click fires nothing and draws. It never cancels the vanilla use (no `addClickUse` for bows). `test_active_rune` fits `BOW_LIKE` so it can be tried. Wands are built (same rule: sneak + right-click fires Active Runes).
- **Q45. Weapon copies carry every effect.** Anything that acts with a weapon (Turret, Allay Squire / Marksman, Boomerang throw, Arrow Rain, Blade Orbit) carries **all** its effects, as if the player used it. **Multishot on a bow turret shoots several different mobs**, not the same mob several times. **Blade Orbit also orbits a sword turret and the Allay Squire.**
- **Q25/Q42. Kill XP grows with the Danger Level**, no cap (section XP).
- **Q34. Weapon Mastery = kills**: +1 Capacity every **300 kills**, same for every weapon. A kill counts as much as its XP allows (farm and spawner kills count less).
- **Q35. Weapons are organised like tools**: named weapons with Traits, Upgrade chains, Relics and Fused Relics.
- **Q41. Quest Types** (base size = Common, only kills that give full XP count): **Hunt** (Combat: kill 20 zombies; Archery: kill 20 skeletons), **Weapon** (30 kills with a given weapon: Flint Sword / Hunter's Bow), **Variety** (kill 6 different mob types), **Distance** (Archery only: 10 kills from far away; the distance grows with the Quest Tier: Common 15, Uncommon 20, Rare 25, Epic 30, Legendary 35 blocks). No Danger Level Quest (players never see the Danger Level).
  - **Archery Quests, issue #841:** `content.quests.ArcheryQuestsModule`, ids `archery_hunt` (20), `archery_weapon` (30), `archery_variety` (6), `archery_distance` (10); sizes and the distances (`quests.archery-distances`, one per Quest Tier) are in `config/quests.yml`. The Distance Quest name shows its blocks ("Kill from 15+ blocks"). Only kills with full XP count (not spawner mobs, not repeat kills). Small decisions: Hunt counts skeleton, stray and bogged (not Wither Skeleton); Distance is measured from the player to the mob when it dies; Weapon reads the bow that shot the arrow.
  - **Combat Quests, issue #840:** `content.quests.CombatQuestsModule`, ids `combat_hunt` (20 zombies), `combat_weapon` (30 kills with the Flint Sword), `combat_variety` (6 different mob types, capped at 12); sizes (`quests.combat-sizes`) are in `config/quests.yml`. Only kills with full XP count.

## Base stats

- Sword damage follows vanilla by tier: Common = stone 5, Uncommon = iron 6, Rare = diamond 7, Epic and Legendary = netherite 8. Durability like tools (`tools.durability-by-tier`, Epic/Legendary 2,031).
- Dagger damage = sword damage × 0.45. A dagger in the main hand: **+10% move speed**.
- Base Attack Speed: sword 1.6, dagger 3.2, axe 0.9, bow 1.0, crossbow 0.8, wand by Rarity 1.0 / 1.25 / 1.5 / 1.75 / 2.0.
- **Sword-like weapons:** `ToolKind.SWORD` and `ToolKind.DAGGER` (a dagger shares the wooden sword base, told apart by `ToolSpec.kind()`). Damage, Attack Speed and the dagger's move speed are in `config/tools.yml` (`sword-damage-by-tier`, `epic-sword-damage`, `dagger-damage-factor`, `*-attack-speed`, `dagger-move-speed`). Their totals (with the Trait and the Runes) are vanilla attributes on the item (`WeaponAttributes`); the dagger's +10% move speed is an `AttributeLayers` layer set by `gameplay.weapons.DaggerSpeed` while it is in the main hand. Hidden test items: `test_sword`, `test_dagger` (Common, vanilla sword models until the textures are in the pack).
- **Families:** the **`SWORD_LIKE` Fit** fits sword, dagger **and axe** (`ToolLoadout.fitsOf`). The axe keeps its own `AXE` Fit too, so Woodcutting Runes still do not fit swords.
- **Axe stats (small decision):** every Rune axe now has Attack Speed 0.9; its damage stays 7 (the vanilla wooden value it already had), `tools.axe-damage`.
- Swords, daggers, bows, crossbows and wands have Mastery from kills (see "Weapon Mastery").
- **Bow-like weapons:** `ToolKind.BOW` and `ToolKind.CROSSBOW` (vanilla bow and crossbow bases). The **`BOW_LIKE` Fit** fits both (and the wand, see "Wands"). Damage (full draw) and Attack Speed are in `config/tools.yml` (`bow-damage-by-rarity` 6 / 7 / 8 / 9 / 10, `crossbow-damage-by-rarity` 10 / 11 / 12 for Uncommon / Rare / Epic, `bow-attack-speed` 1.0, `crossbow-attack-speed` 0.8). They match the vanilla draw and reload times, so no timing is changed. Attack Speed is applied by the Attack Speed Rune (see Q27). A crossbow always shoots at full force (its arrow damage is the full bolt damage).
  - A Rune bow keeps vanilla shooting. Only the item durability is set (no melee attributes, no mining rules).
  - **Arrow damage (small decision):** flat, not vanilla's random crit roll. A shot hits for weapon damage × draw (half draw = half damage). A crossbow always shoots at full force. It is set at `EntityDamageByEntityEvent` LOW priority, so later damage Runes multiply it.
  - **The arrow remembers its damage:** `gameplay.weapons.ShotWeapon` stores the damage on the arrow itself. The weapon copy (so its Runes) is added by Turret, the first Rune that needs it (see the build note).
  - A crossbow below Uncommon uses the Uncommon bolt damage, above Epic the Epic one (no such crossbow is planned).
  - Hidden test items: `test_bow` (Common, 2 slots, Capacity 12 so Laser + Multishot, or Homing + Multishot rank 2, fit together), `test_crossbow` (Uncommon), `test_bow` uses the `hunters_bow` model; `test_crossbow` uses the `iron_crossbow` model.
  - The vanilla bow and crossbow are not touched (no Rune data on the arrow, vanilla damage).
- Arrow damage (full draw) by Rarity 6 / 7 / 8 / 9 / 10. Crossbow bolts 10 / 11 / 12 (Uncommon / Rare / Epic). Wand laser 4 / 5 / 6 / 7 / 8, range 15 / 30 / 60 / 100 / 200.

## Upgrade lines

```
SWORD    Flint Sword (C) ─► Ironbound Sword (U) ─► Tempered Blade (R) ─► Obsidian Blade (E) ─► Kingsblade (L, Blueprint)
SWORD    Bone Sword (C) ─► Blaze Sword (R)
DAGGER   Flint Knife (C) ─► Fang Dagger (U) ─► Shadow Dagger (R) ─► Phantom Dagger (E)
BOW      Hunter's Bow (C) ─► Recurve Bow (U) ─► Longbow (R) ─► Storm Bow (E) ─► Skypiercer (L, Blueprint)
BOW      Scoped Bow (R)
CROSSBOW Iron Crossbow (U) ─► Repeater (R) ─► Siege Crossbow (E)
WAND     Apprentice (C) ─► Adept (U) ─► Arcane (R) ─► Archmage (E) ─► Starfall Wand (L, Blueprint)
RELICS   Combat: Wither Blade, Warden's Fang · Archery: Phoenix Bow, Ghast Wand
FUSED    Wither Blade + Warden's Fang ─► Oblivion · Phoenix Bow + Ghast Wand ─► Sunfire
```
No Combat axes (the Woodcutting axes are the axes).

## Combat weapons

| Lvl | Weapon | Rarity | Damage · Attack Speed | Effect | Recipe idea |
|---|---|---|---|---|---|
| 2 | Flint Sword | Common | 5.5 · 1.6 | +10% damage · 100 durability | 2 flint + 1 stick |
| 3 | Bone Sword | Common | 5 · 1.6 | +20% damage against undead (built-in Smite Rank 1) | 2 bone blocks + 1 stick |
| 2 | Flint Knife | Common | 2.25 · 3.2 | (dagger only) | 1 flint + 1 stick |
| 5 | Ironbound Sword | Uncommon | 6 · 1.6 | 500 durability, Capacity +2 | Flint Sword + 2 iron ingots + Reinforced Handle |
| 7 | Fang Dagger | Uncommon | 2.7 · 3.2 | 15% of hits wither: 25% of the hit over 10 s | Flint Knife + 2 spider eyes + Reinforced Handle |
| 11 | Tempered Blade | Rare | 7 · 1.84 | +15% Attack Speed | Ironbound Sword + 2 diamonds + Gem Setting |
| 12 | Blaze Sword | Rare | 7 · 1.6 | Built-in Fire Aspect I (1 fire damage a second for 4 s; adds to the Rune) | Bone Sword + 2 blaze rods + 1 diamond + Gem Setting |
| 13 | Shadow Dagger | Rare | 3.15 · 3.2 | ×2 damage from behind | Fang Dagger + 2 ink sacs + 1 diamond + Gem Setting |
| 18 | Obsidian Blade | Epic | 8 · 1.28 | Unbreaking 95% · −20% Attack Speed | Tempered Blade + 2 Abyssal Plates + 2 diamond blocks |
| 20 | Phantom Dagger | Epic | 3.6 · 3.2 | Invisible 3 s after a kill (mobs lose track) | Shadow Dagger + 2 phantom membranes + Abyssal Plate + 2 diamond blocks |
| Blueprint | Kingsblade | Legendary | 8 · 1.84 | Unbreaking 95% (no slowness) + 15% Attack Speed · ×1.5 damage against mobs under 30% health | Obsidian Blade + Legendary Core + 2 beacons + 2 netherite blocks |
| Relic | Wither Blade | Legendary | 8 · 1.6 | Each hit withers like the Wither Rune: 50% of its damage again over 10 s (stacks) | — |
| Relic | Warden's Fang (dagger) | Legendary | 3.6 · 3.2 | +5% of the mob's max health per full hit | — |
| Fused | Oblivion | Legendary | 8 · 1.6 | Wither Rune's wither on hit + 5% of max health per full hit | Wither Blade + Warden's Fang + 2 Legendary Cores + 3 netherite blocks + 2 beacons |

## Archery weapons

| Lvl | Weapon | Rarity | Damage · Attack Speed | Effect | Recipe idea |
|---|---|---|---|---|---|
| 2 | Hunter's Bow | Common | 6.6 · 1.0 | +10% damage | 3 string + 3 sticks + 1 flint |
| 4 | Apprentice Wand | Common | 4 · 1.0 | Laser, white, range 15 | 1 blaze rod + 1 amethyst shard + 1 stick |
| 5 | Recurve Bow | Uncommon | 7 · 1.15 | +15% Attack Speed | Hunter's Bow + 2 iron ingots + Reinforced Handle |
| 6 | Iron Crossbow | Uncommon | 10 · 0.8 | 500 durability, Capacity +2 | vanilla crossbow + 3 iron ingots + Reinforced Handle |
| 8 | Adept Wand | Uncommon | 5 · 1.25 | Laser, green, range 30 | Apprentice Wand + 2 amethyst shards + Reinforced Handle |
| 11 | Longbow | Rare | 10 · 0.85 | +25% damage, arrows ×1.5 faster · −15% Attack Speed | Recurve Bow + 2 diamonds + Gem Setting |
| 12 | Arcane Wand | Rare | 6 · 1.5 | Laser, aqua, range 60 | Adept Wand + 2 diamonds + Gem Setting |
| 13 | Repeater | Rare | 11 · 0.8 | One reload loads 3 bolts, one per click | Iron Crossbow + 2 redstone blocks + 1 diamond + Gem Setting |
| 14 | Scoped Bow | Rare | 8 · 1.0 | Zoom while drawing; aimed mob glows (64 blocks) | 3 string + Echo Lens + 1 spyglass + Gem Setting |
| 18 | Archmage Wand | Epic | 7 · 1.75 | Laser, purple, range 100 | Arcane Wand + 2 Abyssal Plates + 4 diamond blocks |
| 19 | Siege Crossbow | Epic | 12 · 0.8 | Bolts pierce every mob in line | Repeater + 2 Abyssal Plates + 2 diamond blocks |
| 20 | Storm Bow | Epic | 9 · 1.0 | 15% chance of lightning where an arrow lands | Longbow + 2 Abyssal Plates + 1 lightning rod + 2 diamond blocks |
| Blueprint | Skypiercer | Legendary | 12.5 · 1.15 | Longbow +25% and fast arrows (no slowness) + Recurve +15% + Storm 15% lightning · arrows never fall | Storm Bow + Legendary Core + 2 beacons + 2 netherite blocks |
| Blueprint | Starfall Wand | Legendary | 8 · 2.0 | Laser, gold, range 200 | Archmage Wand + Legendary Core + 2 beacons + 2 netherite blocks |
| Relic | Phoenix Bow | Legendary | 10 · 1.0 | Fire burst on landing: mobs within 3 blocks burn 4 s, no block damage | — |
| Relic | Ghast Wand | Legendary | 8 · 2.0 | Laser, range 100; every 3rd shot also a ghast fireball, no block damage | — |
| Fused | Sunfire (wand) | Legendary | 10 · 1.5 | Laser, range 100; Phoenix burst + Ghast fireball every 3rd shot | Phoenix Bow + Ghast Wand + 2 Legendary Cores + netherite blocks + beacons |

## Blueprint and Relic sources

- **No Blueprint from Job Levels** (issue #797). Chosen by Claude (small, can be tuned): **Kingsblade** = Trial Chambers ominous vault (1.5%, Combat 20); **Skypiercer** = Pillager Outpost chests (3%, Archery 20); **Starfall Wand** = Legendary-tier Archery Quest (2%, Archery 20).
- **Relics** (Job Level 25 gate, like every Relic; Wither Blade and Warden's Fang are in `config/blueprints.yml`: chests `chests/nether_bridge` and `chests/ancient_city` at 1%, `rune:quests/combat` at 2%): Wither Blade = Nether Fortress chests (1%); Warden's Fang = Ancient City chests (1%); Phoenix Bow = Bastion chests (1%); Ghast Wand = Nether Fortress chests (1%); each also from Legendary-tier Quests of its Job (2%).

## XP (Claude's starting values, tuned with time)

- Account Rate: Combat 1.0, Archery 1.0.
- Base XP per kill: passive animals 0.5 · zombie, skeleton, spider, drowned, husk, stray 4 · creeper, big slime 5 · witch, blaze, pillager 6–8 · enderman, guardian, vindicator 10–12 · evoker 20 · ravager 30 · elder guardian 60 · warden 100 · wither 200 · ender dragon 300.
- **Danger Level bonus: XP × (1 + 5% per Danger Level), no cap.**
- Anti-farm: mobs from spawners and repeated kills in a small area give less. Mastery, Quests and Rune Caches follow the XP (Cache chance = XP × 0.05%).
- **Kill XP:** Combat and Archery are registered (`content.jobs.CombatJobsModule`, Account Rate 1.0), so the Codex Jobs page shows them as playable. `gameplay.combat.KillXpListener` gives the XP on `EntityDeathEvent`. All numbers: `config/combat.yml` (`combat.kill-xp`).
  - **Job:** the last hit decides. Hit by the player with a sword-like item (Rune sword, dagger, axe, or the vanilla wooden sword) → Combat. Hit by an arrow the player shot → Archery. A thrown Rune trident → Combat. A kill by a Rune that hurts by itself: `combat-archery/rune-kills.md`. Fists, vanilla tridents and other hits give nothing. Creative gives nothing.
  - **XP:** base XP of the mob type × (1 + 0.05 × Danger Level at the mob) × spawner × repeat. A mob type not in the config gives 0. Small slimes and magma cubes (size under 3) give 0 (their splits would be a farm).
  - **Spawner (small decision):** a mob from a spawner or a Trial Spawner gives **25%**. It is tagged on the mob when it spawns.
  - **Repeat (small decision):** per player, kills within **8 blocks** in the last **60 s**. The first **4** are full, then each kill loses **15%**, down to **10%** (`RepeatGuard`, memory only).
  - **Extra mob types (small decision):** zombified piglin 4, magma cube 5, wither skeleton 8, ghast 8, plus passive animals cow, pig, sheep, chicken, rabbit at 0.5. Witch, blaze, pillager = 7; enderman, guardian, vindicator = 11.
  - **Fire kills:** a mob killed by a Fire Aspect fire counts for the weapon that lit it (see "Fire Aspect"). Other fires give nothing.
  - **Events:** a kill that gives XP fires `JobActionEvent.kill(…)` (with the kill spot and the weapon), so Rune Caches follow. The kill event also carries the mob type and a `fullXp` flag (false for spawner mobs and repeat kills), so Quests can read them.

## Weapon Mastery

- **Issue #803:** `gameplay.items.KillMasteryListener` adds every kill to `ToolMastery`. **+1 Capacity every 300 kills** (`tools.mastery.weapon-kills`), up to +75% of the base Capacity.
- **A kill counts its share of a full kill:** spawner multiplier × repeat multiplier (see "XP"). The mob type and the Danger Level change nothing. A kill with no XP (or in Creative) counts nothing.
- **Which weapon:** the one that made the kill (held, shot, Wither wound, Fire Aspect fire or weapon copy). The count goes on that weapon in the inventory. If it left the inventory, nothing counts.
- **Small decision:** axes are tools. Their Mastery counts logs only, never kills.
- **Shown like tools:** no tooltip line (D41-34). The Loadout menu shows the Capacity with Mastery added.

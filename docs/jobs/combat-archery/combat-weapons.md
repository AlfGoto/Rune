# Combat weapons: how each one works

Part of `../combat-archery.md`. Numbers live in config. Levels, stats and recipes: the table there.

## Common and Uncommon Combat weapons

- Flint Sword, Bone Sword, Flint Knife (`content.items.CombatWeaponsModule`). All Common; recipes in the same module, in the recipe book at their Combat level (2 / 3 / 2).
- **Flint Sword:** durability 100, built-in Damage +10% (a Trait binding on the `damage` effect, so it multiplies with the Damage Rune). Damage 5 base, shown as 5.5 in the table.
- **Bone Sword:** built-in Smite +20% (a Trait binding on the `smite` effect, so it multiplies with a Smite Rune; only against undead).
- **Flint Knife:** no Trait. Dagger stats and the +10% move speed come from the dagger family.
- **Numbers:** `config/traits.yml` (`flint_sword`, `bone_sword`).
- **Grids (small decision):** Flint Sword `F/F/S` (vertical), Bone Sword `B/B/S` with bone blocks, Flint Knife `F/S`.
- **Textures:** Flint Sword and Bone Sword use their pack textures. The Flint Knife uses the vanilla placeholder model of `test_dagger` until the dagger textures (batch 2) are drawn.
- **2:** Ironbound Sword (Combat 5) and Fang Dagger (Combat 7), both Uncommon, in `CombatWeaponsModule`. Recipes are Upgrades (the Runes carry over).
- **Ironbound Sword:** 500 durability, Capacity +2, no other Trait. Grid `II/WH`: 2 iron ingots, Flint Sword, Reinforced Handle.
- **Fang Dagger:** 15% of melee hits wither: 25% of the hit over 10 s. `FangListener` calls the Wither service (`Withering`) with its own %, so it looks and stacks like the Wither Rune. Grid `EE/KH`: 2 spider eyes, Flint Knife, Reinforced Handle.
- **Numbers:** `config/traits.yml` (`ironbound_sword`, `fang_dagger`).

## Rare Combat weapons

- all three Rare, in `content.items.RareCombatWeaponsModule`. Recipes are Upgrades (the Runes carry over), in the recipe book at Combat 11 / 12 / 13. Numbers: `config/traits.yml` (`tempered_blade`, `blaze_sword`, `shadow_dagger`).
- **Tempered Blade:** +15% Attack Speed, a Trait binding on the `attack_speed` effect (adds to the Attack Speed Rune). Grid `DD/WG`: 2 diamonds, Ironbound Sword, Gem Setting.
- **Blaze Sword:** built-in Fire Aspect I, a melee hit sets the mob on fire for **4 s** (`gameplay.weapons.Burning`, never shortens a longer fire; see `runes.md`). Grid `RR/WD/G `: 2 blaze rods, Bone Sword, 1 diamond, Gem Setting.
- **Shadow Dagger:** **×2 damage from behind** through `WeaponDamage`'s type-specific damage % pipeline, so it multiplies with other damage % sources. "Behind" (small decision) = the player looks the way the mob faces, within **60°** (`behind_angle`), horizontal only. Turret and Allay Squire copy hits do not get the bonus: the damage pipeline skips copy hits. Grid `II/KD/G `: 2 ink sacs, Fang Dagger, 1 diamond, Gem Setting.
- **Textures:** pack textures (`tempered_blade`, `blaze_sword`, `shadow_dagger`).

## Epic Combat weapons

- both Epic, in `content.items.EpicCombatWeaponsModule`. Recipes are Upgrades (the Runes carry over), Combat 18 / 20. Numbers: `config/traits.yml` (`obsidian_blade`, `phantom_dagger`).
- **Obsidian Blade:** Unbreaking 95% (adds to the Unbreaking effect) and −20% Attack Speed (a negative `attack_speed` binding, 1.6 → 1.28). Grid `AWA/D D`: 2 Abyssal Plates, Tempered Blade, 2 diamond blocks.
- **Phantom Dagger:** a kill makes the player **invisible 3 s** (`PhantomListener`). Grid `MAM/DKD`: 2 phantom membranes, Abyssal Plate, Shadow Dagger, 2 diamond blocks.
  - Small decisions: any mob counts (also one that gives no XP). A weapon copy kill (Turret, Allay Squire, Blade Orbit) and a kill by its Wither wound count too (Q45).
  - Invisibility is the vanilla effect: armor and the held item still show to players.
  - "Mobs lose track": mobs within **32 blocks** (`radius`) drop the player as a target, and no mob can target them until the 3 s end. Attacking does not end it. A new kill restarts the 3 s.
  - Look: `phantom_cloak` preset (a smoke puff and a soft sound).

## Legendary, Relics and Fused

Exact recipe grids are small decisions at build time.

**Kingsblade, #830:** `content.items.LegendaryCombatWeaponsModule` + `ExecuteListener`. Legendary sword (8 · 1.6), numbers in `config/traits.yml` (`kingsblade`). Unbreaking 95%, +15% Attack Speed (1.84), no slowness. Blueprint: ominous Trial Vault, 1.5%, Combat 20 (`config/blueprints.yml`); no Quest source. Recipe grid (small decision): `NBN / LWB` = 2 netherite blocks, 2 beacons, Legendary Core, Obsidian Blade. FR name (small decision): "Lame du roi". Blueprint drawing made by `tools/texture-gen/v3/blueprints.py`.
- **×1.5 under 30% health:** health is read **before** the hit (exactly 30% is not under). Melee hits on mobs only (not sweep hits, not players). It multiplies, like every damage %. Weapon copy hits (Turret, Blade Orbit, Allay Squire) keep it (Q45). Feel (small decision): preset `execute` (red dust, low crit sound).

**Combat Relics: Wither Blade, Warden's Fang:** `content.items.CombatRelicsModule` + `CombatRelicsListener` (Warden's Fang only). Legendary, no recipe, base stats from the Legendary sword (8 · 1.6) and dagger (3.6 · 3.2). Numbers in `config/traits.yml` (`wither_blade`, `wardens_fang`).
- **Wither Blade:** the Trait is the effect `wither` (`percent` 50, seconds from `runes.wither.seconds`): `WitherListener` and `Withering` do the rest, so it is the Wither Rune's wither (not the vanilla effect), on melee and arrows, and stacks with an installed Wither Rune. Particles: dark smoke + rare soul (`RelicLooks.WITHER_BLADE`).
- **Warden's Fang:** a melee hit on a mob deals extra damage of 5% of its max health (`max_health_percent`). Small decisions: added after the damage % Runes at HIGHEST priority, so Storm and Gale never multiply it, scaled by the attack bar when the swing starts (`SwingStrength`; spam clicks give nothing), except weapon copy hits (Turret, Blade Orbit) which always get full strength (`WeaponCopies.isCopyHit()`, the copy's own Attack Speed limits it), mobs only (never players). Particles: the Warden Pickaxe's sculk soul + rare sculk pop (`RelicLooks.WARDENS_FANG`). The Trait text says "Each full hit deals…" (EN, FR "Chaque coup plein inflige…", wiki) because of the cooldown scaling.
- Item definitions use a vanilla netherite sword model until the Relic textures are drawn (batch 2).
- **Oblivion (Fused):** `content.items.OblivionModule`. Legendary sword (8 · 1.6), both Traits: the Wither Rune's wither (not the vanilla effect, same as the Wither Blade) and Warden's Fang's 5% of max health. No numbers of its own (it reads `wither_blade` and `wardens_fang`). Recipe (Combat 25, no Blueprint, both Relics consumed): `BCB / WNF / NCN` = 2 beacons, 2 Legendary Cores, Wither Blade, Warden's Fang, 3 netherite blocks. Particles: dark smoke, sculk soul, rare soul (`RelicLooks.OBLIVION`).

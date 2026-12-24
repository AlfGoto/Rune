# Damage, Attack Speed, Wither, Fire Aspect, Infinity

Part of `../combat-archery.md`. Numbers live in config.

## Damage, Smite, Bane of Arthropods

- **Q2. Damage % multiplies**. Every effect adds up as usual (Stacking), **except damage %**: every damage source multiplies (+100% and +100% on 10 damage = 40). May be revisited later.
  - Code: `gameplay.weapons.WeaponDamage` (pure). Melee: the total is on the item (`WeaponStats`, `WeaponAttributes`), so the vanilla tooltip shows it and the game applies it; `WeaponDamageListener` only multiplies by the % that depends on the target (Smite, Bane of Arthropods). A flat vanilla bonus (Strength potion) is added after the %, like in vanilla. Shots: `BowShotListener` multiplies the arrow's damage by the % of the weapon that shot it, when it is shot.
  - A new damage % Rune adds its effect id to `WeaponDamage.EFFECT_IDS`.
- **Q3/Q4. Damage Rune**. Name **Damage**. **One Rune for both families** (the player chooses full damage on one weapon or a bit less on both). Common, **+20% damage per Rank**, normal Common Capacity Cost, **no Max Rank**. Fits sword-like (sword, dagger, axe) and bow-like (bow, crossbow). Config `runes.damage`.
- **Q28. Smite, Bane of Arthropods**: sword-like only. Common, +20% per Rank against their mob type, no Max Rank. Vanilla names (FR: Châtiment, Fléau des arthropodes).
  - Smite = vanilla's undead list, Bane = arthropods (`Tag.ENTITY_TYPES_SENSITIVE_TO_*`).
  - They multiply with Damage (and each other), on melee hits only. No bonus on other mobs.
  - Code: `WeaponDamage.AGAINST`, `WeaponDamageListener`. Config `runes.smite`, `runes.bane_of_arthropods`.

## Attack Speed

- **Q27. Attack Speed = full-power actions per second.** Every weapon has a base: fully drawn shots (bow, crossbow), shots (wand, laser), fully charged hits (sword, dagger, axe). It can be below or above 1. The Rune's % multiplies the base (1 × +40% = 1.4 per second).
  - Code: `gameplay.weapons.AttackSpeed`, `WeaponStats.attackSpeed()` is the total of a weapon. The total of the `attack_speed` effect (Runes on that weapon) is a %.
  - **Sword, dagger, axe:** the total (base × %) is the vanilla attack speed attribute of the item (`WeaponAttributes`), so the attack cooldown refills faster and the vanilla tooltip shows it. Never a layer on the player too: it would count twice.
  - **Bow, crossbow (small decision):** the vanilla draw and reload are timed on the server by the use timer. While the player draws or reloads, the timer is moved forward by (multiplier − 1) ticks every tick (the fraction is kept). Full draw and reload come sooner. The client animation still plays at vanilla speed. **Only the main-hand weapon is sped up:** a bow or crossbow in the offhand works at vanilla speed.
  - Wand, Laser, Turret and Allay read the same total (`AttackSpeed.perSecond`).
- **Q5/Q26. Attack Speed Rune**. One Rune for both families. Common, **+10% per Rank, no Max Rank**. Config `runes.attack_speed` (base 10, per-rank 10), lang `weapon_runes.json`. Fits `SWORD_LIKE` and `BOW_LIKE`. Uses the model in Q27 below.

## Wither and Fire Aspect

- **Q9/Q40. Wither Rune** (was "Bleed"). Legendary, no Rank, both families. Each hit makes the mob take **50% of that hit's damage again over 10 s** (5% per second). **Each hit adds its own wither**: they stack. Build: cheap for the server (one loop over withering mobs, no task per hit). Not the vanilla Wither status effect.
  - Code: `gameplay.weapons.Withering` (service, `wither(mob, player, total, seconds)`; the Fang Dagger reuses it) + `WitherWounds` (pure bookkeeping, tested) + `WitherListener`. One 1-second loop for all mobs, started with the first wound and stopped with the last.
  - Small decisions: the wound is 50% of the hit's **final** damage (after armor). Damage is `MAGIC` caused by the player (kill XP still counts, the Damage Rune never multiplies it, it never makes a new wither). An arrow reads the shooter's main-hand weapon when it lands (a turret arrow reads its copy, `copyOfArrow`); a wand laser shot withers too. Look: `wither` preset (dark smoke on the mob each second). Config `runes.wither` (base 50, seconds 10).
- **Fire Aspect** (Alfred, 2026-12-22; FR: Aura de feu). **Uncommon**, passive, **one Rune for both families**. A hit sets the mob on fire for **4 s**; a new hit restarts the 4 s; fires **never stack** (that is Wither's job). Fire damage = **1 per second per Rank** (Rank 1 = vanilla fire), **no Max Rank**, normal Uncommon Capacity Cost. Damage % never multiplies it. Water and rain put it out, fire-immune mobs don't burn, it never lights blocks. **Fire kills count** (XP, Mastery, Quests) for the weapon that lit the fire.
  - Code: `gameplay.weapons.Burning` (service, `ignite(mob, player, perSecond, weapon)`) + `FireAspectListener` + `content.runes.FireAspectRuneModule`. Config `runes.fire_aspect` (`base` 1, `per-rank` 1, `seconds` 4), lang `fire_aspect.json`. Logo `logo/fire_aspect` (a sword blade in flames).
  - The damage is vanilla fire damage with no damager (no knockback, hit effects like Wither never react to it). The vanilla 1-per-second fire damage is cancelled while this fire burns, so lava, fire blocks, Phoenix Bow and other fires are unchanged. The player is set as the killer.
  - Small decisions: one damage a second, the first one 0.5 s after the hit; the fire is never swallowed by the mob's hurt delay. The **newest hit** decides the strength and the weapon (also when it is weaker). Melee sweep hits don't light (like Wither). Never players or Allays. The look is the vanilla flames.
  - Which weapon: a weapon copy uses its own Runes; an arrow uses the bow that shot it (even after a switch); else the main hand. A thrown Boomerang is not a weapon copy: like its other effects, it reads the item in hand.
  - A Phantom Dagger also cloaks on a fire kill.

## Infinity

- **Infinity** (Alfred, 2026-12-20). Rare, bow-like, passive. **+25% chance per Rank that a shot does not use its arrow**, Max Rank 4 (Rank 4 = never uses one). Works on bows and crossbows; does nothing on a laser (no arrow).
  - The chance is a normal stacked effect, **clamped to 100% in code** (`gameplay.weapons.Infinity`), so the built-in Infinity of the main bow line adds to it (Hunter's 25% · Recurve 40% · Longbow 55% · Storm Bow 70% · Skypiercer 100%).
  - Small decisions: a bow rolls when the arrow is shot, and a saved arrow is **given back** in the same tick (the server takes it before `EntityShootBowEvent`; `setConsumeItem` and `setConsumeArrow` do nothing there, Paper marks both "not currently functional"); a crossbow rolls when it is **loaded** (`EntityLoadCrossbowEvent`), because that is when vanilla takes the arrow. One roll per shot (Multishot's extra arrows use no ammo anyway). A saved arrow can't be picked up (bow: at the shot; crossbow: a flag on the crossbow item (PDC) marks the saved load, so it survives a relog; the next shot reads and clears it). Main hand only; Creative is left alone. Config `runes.infinity` (`base 25`, `per-rank 25`, `max-rank 4`). Logo: `logo/infinity` (a gold infinity loop over an arrow, `tools/texture-gen/v3/runes.py`).

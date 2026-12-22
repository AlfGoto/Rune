# Combat and Archery — design (grilling with Alfred, 2026-12-20)

Two Jobs designed together: they share Runes and mechanics but play differently. Terms are in `../../CONTEXT.md`. Every number lives in config and is tuned by playtests. **Status: design done. Built so far: the sword and dagger Rune weapons, the bow and crossbow Rune weapons, the sword-like and bow-like Fits, the base stats (see "Base stats") and the Combat and Archery Jobs with kill XP (see "XP"), the sword-like Turret and the shared weapon copy, the 4 craftable wands, the Combat Relics Wither Blade and Warden's Fang, the Fused Oblivion, the Allay Squire and Allay Marksman, the Epic Obsidian Blade and Phantom Dagger, the Legendary Kingsblade (with its Blueprint), Arrow Rain, the Fire Aspect Rune.** Build map: "Map: Combat & Archery".

## Weapon families

| Family | Weapons | Job |
|---|---|---|
| Sword-like | sword, dagger (×2 Attack Speed, 45% damage, faster move speed while held), axe (the Woodcutting axes: slower, more damage) | Combat |
| Bow-like | bow, crossbow, wand (laser by default) | Archery |

- **A Rune that fits one weapon of a family fits all of them.** Damage, Attack Speed, Wither, Fire Aspect and Turret fit both families. Smite and Bane of Arthropods are sword-like only (for now). Multishot is bow-like; it also fits what Boomerang fits (pickaxe, axe, shovel, sword-like), where it only works with Boomerang.
- Kill rule (unchanged): the weapon decides the Job. Sword-like kill → Combat, bow-like kill → Archery. A Wither wound kill counts for the family of the weapon that made the wound (not the item in hand).
- The vanilla bow and crossbow stay usable (the starting weapons, like the wooden pickaxe: no Capacity). The wooden sword too. The **shield stays vanilla**.

## Decisions

- **Q1. Names.** "Sword" and "Bow" are the existing **Combat** and **Archery** Jobs.
- **Q2. Damage % multiplies** ***(built)***. Every effect adds up as usual (Stacking), **except damage %**: every damage source multiplies (+100% and +100% on 10 damage = 40). May be revisited later.
  - Built: `gameplay.weapons.WeaponDamage` (pure). Melee: the total is on the item (`WeaponStats`, `WeaponAttributes`), so the vanilla tooltip shows it and the game applies it; `WeaponDamageListener` only multiplies by the % that depends on the target (Smite, Bane of Arthropods). A flat vanilla bonus (Strength potion) is added after the %, like in vanilla. Shots: `BowShotListener` multiplies the arrow's damage by the % of the weapon that shot it, when it is shot.
  - A new damage % Rune adds its effect id to `WeaponDamage.EFFECT_IDS`.
- **Q3/Q4. Damage Rune** ***(built)***. Name **Damage**. **One Rune for both families** (the player chooses full damage on one weapon or a bit less on both). Common, **+20% damage per Rank**, normal Common Capacity Cost, **no Max Rank**. Fits sword-like (sword, dagger, axe) and bow-like (bow, crossbow). Config `runes.damage`.
- **Q5/Q26. Attack Speed Rune** ***(built)***. One Rune for both families. Common, **+10% per Rank, no Max Rank**. Config `runes.attack_speed` (base 10, per-rank 10), lang `weapon_runes.json`. Fits `SWORD_LIKE` and `BOW_LIKE`. Uses the model in Q27 below.
- **Q6. Active Runes on a bow-like weapon fire with sneak + right-click** (right-click alone draws the bow). The one exception to "sneaking = plain tool". ***(built)*** `Triggers.onInteract`: a bow or crossbow in the main hand fires `RuneClickEvent` only while sneaking; plain right-click fires nothing and draws. It never cancels the vanilla use (no `addClickUse` for bows). `test_active_rune` fits `BOW_LIKE` so it can be tried. Wands are built (same rule: sneak + right-click fires Active Runes).
- **Q7/Q8/Q30. Turret** (Active, both families, Rare) ***(sword-like and bow-like built)***. Placed on the block the player looks at; not ground → at the player's feet. **The weapon stays in the hand.** Firing the Rune again removes the turret. Duration by Rank **10 / 20 / 30 / 45 / 60 s, Max Rank 5**. **Cooldown 5 s (was 20), starting when the turret ends** (time out or removed).
  - Built (sword-like): `TurretModule`, config `runes.turret` (`seconds-1..5`, `radius` 3, `recharge` 5, `place-range` 6). The value is the Rank. The sword is an `ItemDisplay` (small decision: standing blade up, a puff and a slash preset `turret`).
  - **Placement (small decision):** only the **top face** of a block counts as ground; a wall, a ceiling or no block in `place-range` puts it at the player's feet.
  - **Bow turret (built):** same `TurretModule` (fits `SWORD_LIKE` and `BOW_LIKE`; a bow or crossbow, not a wand). Sneak + right-click places the bow (same click as every bow Active). Each action of the bow's Attack Speed × `bow-attack-speed-multiplier` (1) shoots a **random hostile mob within `bow-radius` (16)** that the bow can see. **Multishot = 1 + Rank different mobs** (fewer mobs = fewer shots, never the same mob twice in one action). The arrow is made by `WeaponCopies.shoot`: damage with every Damage % (`ShotWeapon.remember`), no pickup, no knockback, shooter = the owner. It carries the copy (`copyOfArrow`) so Wither reads the bow's Runes, never the held item. Ring: 40 particles (`bow-ring-particles`), same `AreaRing`, every 10 ticks. A turret arrow only damages hostile mobs (the others in the line of fire are not hurt). **No ammo is used** (no arrow taken from the inventory), same as Multishot copies. Config `runes.turret.bow-*`, `arrow-speed` (3).
  - Not built yet for the bow turret: Homing (its arrows do not bend yet) and Laser.
  - **Area shown (built):** a ring of about 12 dust particles on the ground at `radius`, drawn every 10 ticks by one `Heartbeat` beat (no task per turret), config `runes.turret.ring-*`. The ring is `gameplay.weapons.AreaRing`, so the bow turret (radius 16) reuses it. Everyone near sees it.
  - **The player can switch items (built):** once placed, the turret ignores the held item. Cause of the old bug: `WitherListener` (and `Withering`'s wound weapon) read the **held** item on every hit by the player, and a turret hit is a hit by the player, so Wither came from the item in hand (none with a pickaxe or an empty hand, the wrong one with another Wither sword). Fixed: during a copy hit they read `WeaponCopies.hittingCopy()`. Damage, Smite, kill XP, broken and locked checks already skipped the held item.
  - **Cooldown (small decision):** the Rune's own cooldown is 0 and the module starts the 5 s at the real end. `CooldownService.startAfter` would block the key during the effect, so a second click could not remove the turret.
  - Ends when removed, timed out, or its owner dies, leaves or changes world.
  - **No knockback, slower clock (built, small decisions):** a turret hit never pushes the mob (`WeaponCopies.hitNoKnockback` restores the target's velocity; the player's own hits and Blade Orbit are unchanged). The bow turret's arrows do the same (no Punch / Knockback). The sword turret's clock is the sword's Attack Speed × `runes.turret.attack-speed-multiplier` (starting value **0.5**, half speed; tunable).
  - **Weapon copy** (built): `gameplay.weapons.WeaponCopy` + `WeaponCopies` (row in `architecture.md`). It snapshots the weapon with every effect source when the turret is placed. A hit is a normal damage by the player, with the damage % already applied once.
- **Q44. Turret attacks.** Bow turret: shoots a **random** hostile mob within 16 blocks, at the bow's Attack Speed. Sword turret: hits **every** hostile mob within 3 blocks, at the sword's Attack Speed.
- **Q9/Q40. Wither Rune** (was "Bleed"). Legendary, no Rank, both families. Each hit makes the mob take **50% of that hit's damage again over 10 s** (5% per second). **Each hit adds its own wither**: they stack. Build: cheap for the server (one loop over withering mobs, no task per hit). Not the vanilla Wither status effect.
  - ***(built)*** `gameplay.weapons.Withering` (service, `wither(mob, player, total, seconds)`; the Fang Dagger reuses it) + `WitherWounds` (pure bookkeeping, tested) + `WitherListener`. One 1-second loop for all mobs, started with the first wound and stopped with the last.
  - Small decisions: the wound is 50% of the hit's **final** damage (after armor). Damage is `MAGIC` caused by the player (kill XP still counts, the Damage Rune never multiplies it, it never makes a new wither). An arrow reads the shooter's main-hand weapon when it lands (a turret arrow reads its copy, `copyOfArrow`); a wand laser shot withers too. Look: `wither` preset (dark smoke on the mob each second). Config `runes.wither` (base 50, seconds 10).
- **Fire Aspect** ***(built)*** (Alfred, 2026-12-22; FR: Aura de feu). **Uncommon**, passive, **one Rune for both families**. A hit sets the mob on fire for **4 s**; a new hit restarts the 4 s; fires **never stack** (that is Wither's job). Fire damage = **1 per second per Rank** (Rank 1 = vanilla fire), **no Max Rank**, normal Uncommon Capacity Cost. Damage % never multiplies it. Water and rain put it out, fire-immune mobs don't burn, it never lights blocks. **Fire kills count** (XP, Mastery, Quests) for the weapon that lit the fire.
  - Built: `gameplay.weapons.Burning` (service, `ignite(mob, player, perSecond, weapon)`) + `FireAspectListener` + `content.runes.FireAspectRuneModule`. Config `runes.fire_aspect` (`base` 1, `per-rank` 1, `seconds` 4), lang `fire_aspect.json`. Logo `logo/fire_aspect` (a sword blade in flames).
  - The damage is vanilla fire damage with no damager (no knockback, hit effects like Wither never react to it). The vanilla 1-per-second fire damage is cancelled while this fire burns, so lava, fire blocks, Phoenix Bow and other fires are unchanged. The player is set as the killer.
  - Small decisions: one damage a second, the first one 0.5 s after the hit; the fire is never swallowed by the mob's hurt delay. The **newest hit** decides the strength and the weapon (also when it is weaker). Melee sweep hits don't light (like Wither). Never players or Allays. The look is the vanilla flames.
  - Which weapon: a weapon copy uses its own Runes; an arrow uses the bow that shot it (even after a switch); else the main hand. A thrown Boomerang is not a weapon copy: like its other effects, it reads the item in hand.
  - A Phantom Dagger also cloaks on a fire kill.
- **Q10/Q32. Allay Squire** ***(built)*** (sword-like weapons): the Allay attacks with that weapon and its effects. **Its own copy of the attack cooldown**: it hits whenever its bar is full, whatever the player does.
  - Built: a 1-tick `Heartbeat` beat on the weapon in the hotbar or offhand (`ActiveEffects.allayTool`, D34): held or not. `WeaponCopy.advance` is its own attack bar. At a full bar it picks the nearest hostile mob to the player (`ZapTargets`, `runes.allay_squire.range` = 16 blocks), sends the Allay (`AllayService.send`) and hits with `WeaponCopies.hit` when it arrives. No mob, or Allay still away: the bar waits full.
  - Works from any weapon in the hotbar or offhand, held or not (D34: the best one wins).
- **Q19/Q32. Allay Marksman** ***(built)*** (bow-like weapons): the Allay shoots with that weapon and its effects, whenever its own copy of the bow is fully drawn (or its laser cooldown is ready).
  - Built: `content.runes.AllayMarksmanModule`, config `runes.allay_marksman`. A 1-tick `Heartbeat` beat on the weapon in the hotbar or offhand (`ActiveEffects.allayTool`, D34): held or not. The Allay shoots **from where it is** (no trip), with a `WeaponCopy`.
  - **Effects carried:** Damage %, Attack Speed, Multishot, Wither, Laser, Homing (arrows), Longbow fast arrows, Repeater's 3 bolts, Phoenix burst, Ghast / Sunfire fireball (its own count), a wand's own laser. Kills give Archery XP and count for Quests with that weapon.
  - Small decisions: range **16** blocks from the player; only a mob **the Allay can see**; the first shot is ready at once; a ready shot waits while there is no mob (it looks again every **5 ticks**). **No ammo, no durability** used. Arrows aim at the middle of the mob, raised for gravity.
  - Small decisions: **Multishot = a fan** like the player's own shot (the "different mobs" rule is the bow turret's). Repeater bolts leave **10 ticks** apart (`bolt-gap-ticks`), so all three hit; the reload starts after the last. A laser uses the laser cooldown (Laser Rune) or the wand's Attack Speed; the player's Recharge does not apply.
  - Small decisions: **an Allay shot only hurts hostile mobs.** Arrows fly through everything else (player, pets, villagers, Allays); beams, fire burst and fireball skip them.
  - `CopyShotEvent` also reaches the bow turret: it now gets the Longbow's fast arrows and the Phoenix burst.
  - Not built: Scoped Bow's zoom and glow (they are for the player's own eyes); homing beams (the Allay already aims them at the mob).
- **Q45. Combat Allay target:** Allay Squire and Allay Marksman go for the **hostile mob nearest to the player**.
- **Allay Squire and Allay Marksman: Epic, no Rank** (chosen with the textures, validated by Alfred 2026-12-20).
- **Q18/Q32. Allay Medic** ***(built)*** (player, Rare): throws **Instant Health I** at its player when not at full health. Cooldown **5 / 4 / 3 / 2 s** by Rank, Max Rank 4.
  - Built: a 4-tick `Heartbeat` beat checks health and the `CooldownService` key `allay_medic`. It needs the Allay present.
  - The heal is the vanilla Instant Health I effect on the player only (2 hearts). The "throw" is a particle arc (`allay_medic` preset), not a real potion entity, so it never heals mobs or other players.
  - The Allay holds a splash potion. Config `runes.allay_medic`.
- Allay Rune names start with "Allay" (existing rule, `CONTEXT.md`): Squire, Marksman, Medic are **Allay Squire, Allay Marksman, Allay Medic**.
- **Q11/Q12/Q29. Blade Orbit** (sword-like, Uncommon, passive). Copies of the sword (with its effects) orbit the player while it is in the main hand and hit hostile mobs they touch, **once per 0.5 s per sword per mob**. Rank = number of swords, evenly spaced, **Max Rank 8**. Each sword lies flat, blade pointing outward. ***(built)***
  - Built: `content.runes.BladeOrbitModule` (Uncommon, `SWORD_LIKE`, `valueIsRank(8)`). One `Heartbeat` beat per tick moves one `ItemDisplay` per sword (seen by everyone) and hits with `WeaponCopies.hit` (damage %, Smite, Wither, kill XP work). The hit limit is `HitGate` (one hit per sword per mob per interval). Config `runes.blade_orbit`, lang `weapon_runes.json`.
  - Small decisions: circle radius **2 blocks**, **1 block** above the feet, **12°/tick** (one turn = 1.5 s), a sword touches a mob within **1 block**, interval **0.5 s**. Swords start evenly spaced and keep their spacing while turning. Hostile mobs only (`ZapTargets`). The mob's vanilla hurt-immunity is reset before each hit so every sword keeps its own 0.5 s limit.
  - The copy is refreshed every tick from the main-hand weapon (swap the sword and the orbit follows; Rune changes apply at once). The orbit disappears when the sword leaves the main hand, on death, quit or world change.
  - **Sword turret and Allay Squire (Q45, built):** the orbit engine is the shared `BladeOrbits` (`gameplay.weapons`, provided by `BladeOrbitModule`). A turret placed from a sword with Blade Orbit has its own orbit around the turret; the Allay Squire has its own orbit around the Allay (needs Blade Orbit on the Squire's sword). Same Rank (swords), same radius, same 0.5 s hit limit (own limit per carrier, so the player's swords and the turret's both hit). The turret's orbit hits with knockback (only the turret's own hits never push). The orbit ends with the turret, or when the Allay or the Squire Rune is gone.
  - Not built yet: orbiting the flying sword (it waits for that feature).
- **Laser Rune** (bow-like, Epic, Alfred's notes). The bow shoots a straight particle beam instead of an arrow: **no draw**, one click, then a cooldown. The beam goes through mobs. Range by Rank **15 / 30 / 60 / 200**, Max Rank 4.
- **Q14. Laser numbers.** **100% damage** of a fully drawn arrow to every mob on the beam. Cooldown **1 s**, shortened by Attack Speed. **Allays are never hit** (they are the player's helpers). ***(built)***
  - `gameplay.weapons.LaserShot` (shared, wands reuse it): ray from the eyes, stops at the first solid block, hits every `Mob` on the line (each mob's box is **0.4 block bigger on every side**, so the beam is forgiving), damage with the arrow damage type (caused by the player). Beam = dust particles (about 2 per block, at most 400), preset `laser`.
  - `content.runes.LaserRuneModule`: Epic, `BOW_LIKE`, Max Rank 4, config `runes.laser` (`range-1..4` = 15 / 30 / 60 / 200, `cooldown-seconds` 1). Cooldown = `cooldown-seconds` / Attack Speed multiplier (+100% = 0.5 s); `CooldownService` key `laser`.
  - **Trigger (small decision):** a plain right-click with a Rune bow or crossbow that has the Laser Rune fires the beam and cancels the vanilla use (no draw, no crossbow loading). Sneak + right-click stays for Active Runes (Q6). Damage = weapon damage with the damage % of the main-hand weapon (`WeaponDamage.apply`). Mobs only, never players.
  - Arrow Rain's beams (see Q15/Q16) and the Allay Marksman's beams are built. Not built yet: bow Turret beams. A wand does nothing with the Laser Rune (built: `LaserRuneModule` skips `ToolKind.WAND`).
- **Wands** ***(built: Apprentice, Adept, Arcane, Archmage)***: `ToolKind.WAND` (bow-like, `BOW_LIKE` Fit, base item = blaze rod, no vanilla use; `Triggers.isBowLike` knows it, so Active Runes fire on sneak + right-click). `content.items.WandsModule` registers the 4 wands, their Archery 4 / 8 / 12 / 18 recipes (each an Upgrade of the one before) and `WandListener`.
  - **Right-click fires `LaserShot`** (no draw; sneak + right-click stays for Active Runes). Damage = the wand's damage with the damage % of its Runes (`WeaponDamage.apply`). Wait between shots = 1 / base Attack Speed, shortened by the Attack Speed Rune (`LaserShot.cooldownSeconds`, `CooldownService` key `wand_laser`).
  - **Numbers:** damage 4 / 5 / 6 / 7 and Attack Speed 1.0 / 1.25 / 1.5 / 1.75 in `config/tools.yml` (`wand-damage-by-rarity`, `wand-attack-speed-by-rarity`, 5 values: Legendary 8 / 2.0 is the Starfall Wand). Range 15 / 30 / 60 / 100 (Legendary 200) in `config/traits.yml` (`traits.wand.range_<rarity>`): it is the value of the wand's Trait effect `wand_laser`.
  - **Colour:** each Rarity has a preset `wand_laser_<rarity>` in `EffectPresets` (white, green, aqua, light purple, gold), same beam as the `laser` preset.
  - **Recipe grids (small decisions):** Apprentice = amethyst shard, stick, blaze rod on a diagonal. Adept = 2 amethyst shards + Apprentice + Reinforced Handle. Arcane = 2 diamonds + Adept + Gem Setting. Archmage = 4 diamond blocks + 2 Abyssal Plates + Arcane.
  - **Durability (small decision):** each shot costs 1 durability; the last shot leaves the wand Broken (0), and a Broken wand does not fire.
  - **Laser kills give Archery XP:** `KillXpListener` sees a laser hit (arrow damage type, caused by the player) and credits the held weapon (wand or bow), same for the Laser Rune.
  - Bow-like Runes that only act on arrows (e.g. Multishot) fit a wand and do nothing there.
  - Not built yet: Multishot / Q13 on a wand.
- **Laser colour:** the Rarity colour of the tooltip. The Laser Rune is Epic → **light purple**. Wands use the colour of their own Rarity.
- **Q22. The Laser Rune does nothing on a wand** (allowed, useless).
- **Multishot** ***(built)*** (bow-like, Rare, Alfred's notes). Rank = extra projectiles **+1 / +2 / +3…, no Max Rank**. The shots go roughly the same way as the base one.
  - Built: `content.runes.MultishotRuneModule` (fits `BOW_LIKE`, Capacity 3 / 4 / 5…), `gameplay.weapons.Multishot` (pure maths) and `MultishotListener`. On `EntityShootBowEvent` (main hand, Rune bow or crossbow) it copies the arrow N times with `Entity.copy`, so each copy carries the base arrow's damage (Damage % included), crit, fire and tipped effects.
  - Small decisions: copies fan out **2.4°** per pair left / right of the base shot plus **±0.9°** random pitch; copies **cannot be picked up** (no free arrows); no extra ammo is used. Config `runes.multishot` (`base 1`, `per-rank 1`, `spread-degrees`, `pitch-jitter-degrees`), lang `weapon_runes.json`.
- **Multishot + Boomerang** ***(built, D20 combo)***. On a tool or sword-like weapon with **Boomerang**, each throw sends **one extra copy per Multishot Rank**. Without Boomerang, Multishot does nothing there. Built: `BoomerangModule`, `gameplay.woodcutting.BoomerangExtras`, config `runes.boomerang.extra-*`. Small decisions:
  - **Tools:** the copies break different blocks within **2 blocks** of the target, the target's type first, then the nearest. Only natural blocks made for that tool that it can harvest, never one that holds things (chest, spawner…). Fewer blocks = fewer copies. Each copy is a normal tool break (XP, wear, Treefeller, Tunneler…). No block at the target = no throw at all.
  - **Sword-like:** the copies go to the **hostile** mobs in sight within **4 blocks** of the mob the weapon is thrown at, nearest first, one mob each. Copies with no mob to aim at (or no mob on the look line) fly beside the throw, **20°** apart per pair. On the way back every copy hits what it passes. Vanilla hurt immunity applies (like Multishot's arrows).
  - Only the real throw makes sounds. The weapon can be thrown again once every copy is back.
- **Q13. Laser + Multishot = several lasers**, one per extra projectile, almost parallel. ***(built)*** Multishot Rank N + Laser = N+1 beams. `LaserRuneModule` fires the base beam, then one `LaserShot.fire(..., yawOffset)` per extra, using `Multishot.extra` / `Multishot.yawOffset`. Small decisions: **0.8°** per pair (config `runes.laser.multishot-spread-degrees`); one cooldown for the whole click; each beam hurts a mob on its own (hit delay reset), so a mob on all beams takes N+1 hits.
- **Q15/Q16. Arrow Rain** (bow-like, Active, Epic). **One volley**, centred where the player looks, up to **64 blocks** (beyond or at the sky: nothing, no cooldown). Radius **3 / 5 / 7 / 9** by Rank, Max Rank 4. Arrows = radius × 4 (12 / 20 / 28 / 36) + Multishot's extra ones. Cooldown **5 s** (was 20). The arrows use the bow's Runes (Damage, Multishot; Laser = beams from the sky). The rain hurts **every mob**, like the Laser (Alfred, 2026-12-22). The edge of the area shows with particles. ***(built)***
  - Built: `content.runes.ArrowRainModule` + `ArrowRain`, config `runes.arrow_rain`. The value is the radius. Sneak + right-click; the circle shows at once, the volley falls **0.5 s** later. The arrows are weapon copy arrows (Damage, Wither, Homing, Archery XP).
  - **Aim:** the block or mob looked at (passive mobs too). Small decision: a wall or ceiling puts the circle on the ground below it.
  - **The volley (small decisions):** spread over the blocks of the circle, from **14 blocks** above (lower under a ceiling), speed 1.5. It uses no arrows from the inventory and no durability. The arrows disappear after 5 s.
  - **Targets (Alfred, 2026-12-22):** rain arrows, rain beams and their Trait effects hurt **every mob**: passive ones, villagers and pets too. Never players, Allays or `IgnoredMobs`. Homing still bends towards hostile mobs only. The bow Turret and the Allay Marksman still hurt hostile mobs only.
  - **No mob is missed (Alfred, 2026-12-22):** every mob in the circle takes **at least one hit per volley**, also with more mobs than arrows. "In the circle" = inside it when the volley lands. A mob can still take more than one hit.
    - How: the arrows (or beams) are aimed at the mobs first, the rest are spread. When the volley lands (0.6 s after the arrows start; beams at once), each mob nothing hurt takes one hit of the weapon copy (`WeaponCopies.strike`): same damage, Runes, Wither, Archery XP. It adds no arrow.
    - Small decisions: a mob the arrows can't reach (above a ceiling, in a cave below the ground, more than 14 blocks down) is not in the circle. Under a roof it is: the rain starts under the ceiling. The extra hit shoots nothing, so it brings no fire burst, lightning or fireball.
  - **Beams (small decisions):** a Rune bow with Laser, or a wand, rains one beam per arrow. Light purple; a wand keeps its Rarity colour. A mob hit by several beams takes one hit (like arrows).
  - **Weapon Traits are on the rain too** (Q45, `CopyShotEvent`): Longbow fast arrows, Phoenix burst where each arrow lands, Ghast / Sunfire fireball on wand beams, Storm Bow lightning. Same Traits as the bow Turret and the Allay Marksman, with the rain's targets. The lightning strikes the mob hit (passive too) and the hostile mobs around it, like the player's own arrow.
- **Q17. Boomerang fits sword-like weapons.** The thrown weapon's trip out ends at the **first mob it hits** (with the weapon's effects). On the way back, every mob it passes through is hit too. Range as D20. **Built:** a sword-like weapon throws at mobs (no block needed; one throw per full-power action: the wait is 1 / Attack Speed of the weapon, so Attack Speed Runes speed it up). A hit is a normal player attack, so Damage, Smite and the weapon's other effects apply. A mob is hit when it is within 1.2 blocks. A solid block turns it back. The first mob is hit again on the way back if the weapon passes it. Axes, pickaxes and shovels still throw at blocks.
- **Q28. Smite, Bane of Arthropods** ***(built)***: sword-like only. Common, +20% per Rank against their mob type, no Max Rank. Vanilla names (FR: Châtiment, Fléau des arthropodes).
  - Smite = vanilla's undead list, Bane = arthropods (`Tag.ENTITY_TYPES_SENSITIVE_TO_*`).
  - They multiply with Damage (and each other), on melee hits only. No bonus on other mobs.
  - Built: `WeaponDamage.AGAINST`, `WeaponDamageListener`. Config `runes.smite`, `runes.bane_of_arthropods`.
- **Q27. Attack Speed = full-power actions per second.** Every weapon has a base: fully drawn shots (bow, crossbow), shots (wand, laser), fully charged hits (sword, dagger, axe). It can be below or above 1. The Rune's % multiplies the base (1 × +40% = 1.4 per second).
  - **Built:** `gameplay.weapons.AttackSpeed`, `WeaponStats.attackSpeed()` is the total of a weapon. The total of the `attack_speed` effect (Runes on that weapon) is a %.
  - **Sword, dagger, axe:** the total (base × %) is the vanilla attack speed attribute of the item (`WeaponAttributes`), so the attack cooldown refills faster and the vanilla tooltip shows it. Never a layer on the player too: it would count twice.
  - **Bow, crossbow (small decision):** the vanilla draw and reload are timed on the server by the use timer. While the player draws or reloads, the timer is moved forward by (multiplier − 1) ticks every tick (the fraction is kept). Full draw and reload come sooner. The client animation still plays at vanilla speed. **Only the main-hand weapon is sped up:** a bow or crossbow in the offhand works at vanilla speed.
  - Wand, Laser, Turret and Allay will read the same total (`AttackSpeed.perSecond`) when they are built.
- **Q45. Weapon copies carry every effect.** Anything that acts with a weapon (Turret, Allay Squire / Marksman, Boomerang throw, Arrow Rain, Blade Orbit) carries **all** its effects, as if the player used it. **Multishot on a bow turret shoots several different mobs**, not the same mob several times. **Blade Orbit also orbits a sword turret and the Allay Squire.**
- **Sword Arrow** (Alfred, 2026-12-20). Legendary, no Rank, **sword-like** (it is installed on the sword).
  - A shot from a bow-like weapon that uses arrows (bow, crossbow) **shoots the sword instead of the arrow**. The flying sword hits like the sword, **with all its effects** (weapon copy). The bow's damage % multiplies too (Q2).
  - **Never with a laser** (Laser Rune bow, wands): a beam shoots no arrow, so no sword.
  - **The sword drops where it lands** (block or mob). **The bow's Infinity chance = chance the sword stays in the inventory** and does not drop.
  - **Works with the sword and bow Runes.** Multishot = extra flying swords. **Turret on the sword** = the sword turret is placed where the sword arrow hits. **Blade Orbit on the sword** = the orbit swords circle the flying sword.
  - If easy: the sword shows in the bow while drawing.
  - Claude's small decisions (can be tuned): name **Sword Arrow**; the sword used is the first one with the Rune in the hotbar (left to right), then the rest of the inventory; the player still needs one arrow to draw (vanilla client), but the shot does not use it; Multishot's extra swords are copies: they hit like the sword but never drop, and only the real sword rolls Infinity; the Turret only places when its cooldown is ready (one turret, from the real sword); the orbit circles the sword during its flight only; the dropped sword glows, never despawns, can't burn, and comes back to the inventory if it falls into the void. Only the player's own shots shoot the sword (not a bow turret, Arrow Rain or Allay Marksman).
- **Infinity** ***(built)*** (Alfred, 2026-12-20). Rare, bow-like, passive. **+25% chance per Rank that a shot does not use its arrow**, Max Rank 4 (Rank 4 = never uses one). Works on bows and crossbows; does nothing on a laser (no arrow).
  - The chance is a normal stacked effect, **clamped to 100% in code** (`gameplay.weapons.Infinity`), so the built-in Infinity of the main bow line adds to it (Hunter's 25% · Recurve 40% · Longbow 55% · Storm Bow 70% · Skypiercer 100%).
  - Small decisions: a bow rolls when the arrow is shot, and a saved arrow is **given back** in the same tick (the server takes it before `EntityShootBowEvent`; `setConsumeItem` and `setConsumeArrow` do nothing there, Paper marks both "not currently functional"); a crossbow rolls when it is **loaded** (`EntityLoadCrossbowEvent`), because that is when vanilla takes the arrow. One roll per shot (Multishot's extra arrows use no ammo anyway). A saved arrow can't be picked up (bow: at the shot; crossbow: a flag on the crossbow item (PDC) marks the saved load, so it survives a relog; the next shot reads and clears it). Main hand only; Creative is left alone. Config `runes.infinity` (`base 25`, `per-rank 25`, `max-rank 4`). Logo: `logo/infinity` (a gold infinity loop over an arrow, `tools/texture-gen/v3/runes.py`).
- **Homing** (Alfred, 2026-12-20). Legendary, no Rank, **bow-like**.
  - **Every projectile of the bow bends to hit an enemy:** arrows, Multishot's extra ones, sword arrows (Sword Arrow). **A laser beam bends too.**
  - Weapon copies carry it (Q45): a bow turret, Arrow Rain and the Allay Marksman shoot homing arrows too.
  - Claude's small decisions (can be tuned): each projectile picks the **hostile mob closest to its own flight line**, in a 30° cone ahead, up to 80 blocks (Alfred: Legendary, it can be very strong; capped at 80 for performance), in line of sight; Multishot's projectiles pick different mobs when there are enough; no target = flies straight as usual. Turn speed is limited, so it curves (no instant turn). A laser beam curves through its target, then goes on to its full range.
- **Flying Sword** (Alfred, 2026-12-20; murim / cultivation novels: people fly standing on their sword). Legendary, **Active**, **sword-like**.
  - **Fire = creative flight**, the player **standing on a big copy of the sword**.
  - **The player is flying right away** (Alfred): no double jump needed. Claude's small decision: a small push up (about 1 block) so they lift off the ground.
  - **Flight time by Rank: 5 / 10 / 20 / 60 s / unlimited, Max Rank 5.**
  - **Cooldown 120 s.**
  - **When the flight ends, the sword stays where it is, in the air** (parked). **The sword never leaves the inventory.** A **left click** with the sword (or a click on the parked sword) stops the flight and the standing state: the big copy goes, the player falls (no fall damage), the cooldown starts.
  - **While the sword is parked, the player switches tools freely** (the sword stays in the inventory; only a left click with the Flying Sword in hand ends it). A utility too: "let the player aura farm a bit" (Alfred).
  - Claude's small decisions (can be tuned):
    - **The parked sword is solid**: players can stand on it (that is what the lily pad idea was for). Built as a big `ItemDisplay` of the sword's own item model (no new texture), flat, blade forward, plus a **row of small invisible Shulkers** under it for the collision and the click (a Shulker really turns invisible, and a row can be as long as the sword). No block is placed in the world.
    - During the flight the sword stays in the main hand (the big one under the feet is a copy). The flight ends when time is up, when the player fires the Rune again (the way to stop an unlimited flight), or when they switch away from the sword. It then parks under the player's feet, so they land on it. **Parked height = 0.1 below the feet** (Alfred): feet at y 4.56 → the sword's top surface at y 4.46, so it does not glitch into the player. Not snapped to blocks.
    - Cooldown starts when the flight or the parked state ends.
    - Only its owner can end it. On logout, death, world change or plugin stop the parked sword is removed (the sword is still in the inventory, or drops with the player on death like any item).
    - The Shulkers are tagged and ignored by every mob system (kill XP, Danger Level, Zap, Turret, Homing, Blade Orbit, Allay, health bars): one shared check, `IgnoredMobs` (`docs/architecture.md`).
    - Double Jump leaves the player alone during the flight (both use `allowFlight`).
    - Feel: a soft cloud trail under the sword in flight, a sword hum when it parks and when it is taken back.
  - **Built (the flight, #870):** `content.runes.FlyingSwordModule`, config `runes.flying_sword` (`seconds-1..5` = 5 / 10 / 20 / 60 / 0 = unlimited, `recharge` 120, `lift` 1, `scale` 3, `trail-interval` 3). The value is the Rank.
    - Fire = `setAllowFlight` + `setFlying` at once, a 1 block lift when there is room, and an `ItemDisplay` of the sword (flat, blade forward).
    - **The sword rides the player** (`addPassenger`, no per-tick teleport, so it never lags). It is translated down by the player's current height + 0.05 (follows Growth / Shrink / Worm Form). A `Heartbeat` beat only updates the turn (1 tick of interpolation), mounts it again if a teleport dropped it, and counts the time. It is taken off the player before any teleport (a passenger can block a dimension change).
    - **The display's own rotation stays yaw 0, pitch 0** (spawn and every remount use `upright(...)`). Only the transformation turns the sword: it follows the player's yaw (flat, never the pitch), and each turn update restarts the interpolation (`setInterpolationDelay(0)`).
    - **#871 (parked sword) must take it off the player before parking it.**
    - It ends on time, on a second fire, or when the sword leaves the main hand (then it parks, see below).
    - **Built (the parked sword, #871):** `ParkedSwords` (`content.runes`), config `park-gap` 0.1, `hold-seconds` 0.5.
      - When the flight ends (time, second fire, sword switched away) the big copy parks under the feet (**the sword stays in the inventory**): the top surface is 0.1 below the feet, not snapped to blocks. The copy leaves the player (`leaveVehicle`) and keeps its blade direction.
      - **Solid part = a row of small invisible Shulkers** (`part-size` 0.6 each, `SCALE` attribute). A Shulker is a living entity, so `setInvisible` really hides it. A free Shulker snaps to the block grid, so **each one rides its own invisible `BlockDisplay`** and keeps any height. The row follows the blade direction (the angle the display is turned), from the tip to the end of the handle, parts at most 0.8 x `part-size` apart (they overlap, no gap, at any angle). The count comes from the sword length (`scale` x sqrt 2) and `part-size`, never hardcoded. The top of every part is the top surface (0.1 below the feet). No AI, silent, invulnerable, no gravity, not persistent, no loot; set invisible before they are added to the world (no flash). Tagged with the owner and with `IgnoredMobs`. Spawned **before** the flight goes off, so the player never falls through. A Heartbeat check puts a part back at its height if it drifts. Iron golems and arrows ignore them (`EntityTargetEvent` and `ProjectileHitEvent` are cancelled). A Shulker should survive Peaceful (it is a golem in the code, not a Monster): unverified in game.
      - **The player stops dead:** velocity 0, put 0.001 above the surface (yaw and pitch kept), flight off, then held still for `hold-seconds` (`AttributeLayers` layer `flying_sword_hold` on movement speed, velocity zeroed each tick; cleared on quit, death, world change, plugin stop and join).
      - **Left click with the Flying Sword in hand = stop** (flight and parked state: the copy goes, the player falls with no fall damage, the **120 s cooldown starts now**, a hum). **A left or right click on any part by the owner** does the same. Others can stand on it but cannot end it. If one part is gone, the parked state ends at once.
      - **Never lost, never doubled:** the sword is never taken out of the inventory, so there is nothing to give back. Quit, world change and plugin stop only remove the copy and the Shulkers.
      - A left click with the sword **during** the flight ends it plainly (no parking) and starts the recharge at once. Death, quit, world change and plugin stop do the same.
      - If the display is gone when the flight ends, the end is plain too: nothing is parked.
      - **Not built (needs Alfred):** a standing, motionless body on the sword (no walking legs). The client plays the leg swing itself and a plugin cannot switch it off. Options: (1) sit the player on an invisible entity (legs stop, but a sitting pose: not wanted); (2) hide the real player and show a copy with their skin (displays or a Mannequin): a rider copy also shows a sitting pose, so it needs a standing copy that is not a rider and keeps its position in sync, and the hide and restore must be shared with `WormFormModule`; (3) keep the legs as they are.
    - Presets `flying_sword`, `flying_sword_trail` and `flying_sword_hum` (parked / taken back). `DoubleJump` skips a player who is flying. Rank 5 uses the description `flying_sword_toggle.desc` (no duration).
    - Logo: `logo/flying_sword` (a figure standing on a big flat sword, `tools/texture-gen/v3/runes.py`), Legendary stone, Rank numerals I–V.
    - **Capacity Cost: 8 / 9 / 10 / 11 / 12 for Ranks 1 to 5** (Legendary default, kept; balancing numbers, can be tuned). Test with the hidden `test_sword_big` (Capacity 12). On join, a Survival or Adventure player loses saved flight (a crash mid-flight); Double Jump grants it again.
- **Q25/Q42. Kill XP grows with the Danger Level**, no cap (section XP).
- **Q34. Weapon Mastery = kills**: +1 Capacity every **300 kills**, same for every weapon. A kill counts as much as its XP allows (farm and spawner kills count less). ***(built, see "Built: weapon Mastery")***
- **Q35. Weapons are organised like tools**: named weapons with Traits, Upgrade chains, Relics and Fused Relics.
- **Q41. Quest Types** (base size = Common, only kills that give full XP count): **Hunt** (Combat: kill 20 zombies; Archery: kill 20 skeletons), **Weapon** (30 kills with a given weapon: Flint Sword / Hunter's Bow), **Variety** (kill 6 different mob types), **Distance** (Archery only: 10 kills from far away; the distance grows with the Quest Tier: Common 15, Uncommon 20, Rare 25, Epic 30, Legendary 35 blocks). No Danger Level Quest (players never see the Danger Level).
  - **Built (Archery Quests, issue #841):** `content.quests.ArcheryQuestsModule`, ids `archery_hunt` (20), `archery_weapon` (30), `archery_variety` (6), `archery_distance` (10); sizes and the distances (`quests.archery-distances`, one per Quest Tier) are in `config/quests.yml`. The Distance Quest name shows its blocks ("Kill from 15+ blocks"). Only kills with full XP count (not spawner mobs, not repeat kills). Small decisions: Hunt counts skeleton, stray and bogged (not Wither Skeleton); Distance is measured from the player to the mob when it dies; Weapon reads the bow that shot the arrow.
  - **Built (Combat Quests, issue #840):** `content.quests.CombatQuestsModule`, ids `combat_hunt` (20 zombies), `combat_weapon` (30 kills with the Flint Sword), `combat_variety` (6 different mob types, capped at 12); sizes (`quests.combat-sizes`) are in `config/quests.yml`. Only kills with full XP count.

## Build note (Alfred)
Shared code first, then features. The weapon foundations (families, base stats, Attack Speed, damage pipeline, kill XP) come before any weapon or Rune. "Weapon copy" (act with a weapon and carry all its effects) is built once, by the first Rune that needs it (Turret), and reused by Arrow Rain, Blade Orbit, Boomerang and the Allay. Wither's damage over time is one cheap loop.

## Base stats
- Sword damage follows vanilla by tier: Common = stone 5, Uncommon = iron 6, Rare = diamond 7, Epic and Legendary = netherite 8. Durability like tools (`tools.durability-by-tier`, Epic/Legendary 2,031).
- Dagger damage = sword damage × 0.45. A dagger in the main hand: **+10% move speed**.
- Base Attack Speed: sword 1.6, dagger 3.2, axe 0.9, bow 1.0, crossbow 0.8, wand by Rarity 1.0 / 1.25 / 1.5 / 1.75 / 2.0.
- **Built (sword-like weapons):** `ToolKind.SWORD` and `ToolKind.DAGGER` (a dagger shares the wooden sword base, told apart by `ToolSpec.kind()`). Damage, Attack Speed and the dagger's move speed are in `config/tools.yml` (`sword-damage-by-tier`, `epic-sword-damage`, `dagger-damage-factor`, `*-attack-speed`, `dagger-move-speed`). Their totals (with the Trait and the Runes) are vanilla attributes on the item (`WeaponAttributes`); the dagger's +10% move speed is an `AttributeLayers` layer set by `gameplay.weapons.DaggerSpeed` while it is in the main hand. Hidden test items: `test_sword`, `test_dagger` (Common, vanilla sword models until the textures are in the pack).
- **Built (families):** the **`SWORD_LIKE` Fit** fits sword, dagger **and axe** (`ToolLoadout.fitsOf`). The axe keeps its own `AXE` Fit too, so Woodcutting Runes still do not fit swords.
- **Axe stats (small decision):** every Rune axe now has Attack Speed 0.9; its damage stays 7 (the vanilla wooden value it already had), `tools.axe-damage`.
- Swords, daggers, bows, crossbows and wands have Mastery from kills (see "Built: weapon Mastery").
- **Built (bow-like weapons):** `ToolKind.BOW` and `ToolKind.CROSSBOW` (vanilla bow and crossbow bases). The **`BOW_LIKE` Fit** fits both (and the wand, see "Wands"). Damage (full draw) and Attack Speed are in `config/tools.yml` (`bow-damage-by-rarity` 6 / 7 / 8 / 9 / 10, `crossbow-damage-by-rarity` 10 / 11 / 12 for Uncommon / Rare / Epic, `bow-attack-speed` 1.0, `crossbow-attack-speed` 0.8). They match the vanilla draw and reload times, so no timing is changed. Attack Speed is applied by the Attack Speed Rune (see Q27). A crossbow always shoots at full force (its arrow damage is the full bolt damage).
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
| Fused | Oblivion | Legendary | 8 · 1.6 | Wither Rune's wither on hit + 5% of max health per full hit | Wither Blade + Warden's Fang + 2 Legendary Cores + 3 netherite blocks + 2 beacons (built) |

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

Exact recipe grids are small decisions at build time.

**Built (Kingsblade, #830):** `content.items.LegendaryCombatWeaponsModule` + `ExecuteListener`. Legendary sword (8 · 1.6), numbers in `config/traits.yml` (`kingsblade`). Unbreaking 95%, +15% Attack Speed (1.84), no slowness. Blueprint: ominous Trial Vault, 1.5%, Combat 20 (`config/blueprints.yml`); no Quest source. Recipe grid (small decision): `NBN / LWB` = 2 netherite blocks, 2 beacons, Legendary Core, Obsidian Blade. FR name (small decision): "Lame du roi". Blueprint drawing made by `tools/texture-gen/v3/blueprints.py`.
- **×1.5 under 30% health:** health is read **before** the hit (exactly 30% is not under). Melee hits on mobs only (not sweep hits, not players). It multiplies, like every damage %. Weapon copy hits (Turret, Blade Orbit, Allay Squire) keep it (Q45). Feel (small decision): preset `execute` (red dust, low crit sound).

**Built (Combat Relics: Wither Blade, Warden's Fang):** `content.items.CombatRelicsModule` + `CombatRelicsListener` (Warden's Fang only). Legendary, no recipe, base stats from the Legendary sword (8 · 1.6) and dagger (3.6 · 3.2). Numbers in `config/traits.yml` (`wither_blade`, `wardens_fang`).
- **Wither Blade:** the Trait is the effect `wither` (`percent` 50, seconds from `runes.wither.seconds`): `WitherListener` and `Withering` do the rest, so it is the Wither Rune's wither (not the vanilla effect), on melee and arrows, and stacks with an installed Wither Rune. Particles: dark smoke + rare soul (`RelicLooks.WITHER_BLADE`).
- **Warden's Fang:** a melee hit on a mob deals extra damage of 5% of its max health (`max_health_percent`). Small decisions: added after the damage % Runes at HIGHEST priority, so Storm and Gale never multiply it, scaled by the attack cooldown (spam clicks give nothing), except weapon copy hits (Turret, Blade Orbit) which always get full strength (`WeaponCopies.isCopyHit()`, the copy's own Attack Speed limits it), mobs only (never players). Particles: the Warden Pickaxe's sculk soul + rare sculk pop (`RelicLooks.WARDENS_FANG`). The Trait text says "Each full hit deals…" (EN, FR "Chaque coup plein inflige…", wiki) because of the cooldown scaling.
- Item definitions use a vanilla netherite sword model until the Relic textures are drawn (batch 2).
- **Oblivion (Fused, built):** `content.items.OblivionModule`. Legendary sword (8 · 1.6), both Traits: the Wither Rune's wither (not the vanilla effect, same as the Wither Blade) and Warden's Fang's 5% of max health. No numbers of its own (it reads `wither_blade` and `wardens_fang`). Recipe (Combat 25, no Blueprint, both Relics consumed): `BCB / WNF / NCN` = 2 beacons, 2 Legendary Cores, Wither Blade, Warden's Fang, 3 netherite blocks. Particles: dark smoke, sculk soul, rare soul (`RelicLooks.OBLIVION`).

## Blueprint and Relic sources
- **No Blueprint from Job Levels** (issue #797). Chosen by Claude (small, can be tuned): **Kingsblade** = Trial Chambers ominous vault (1.5%, Combat 20); **Skypiercer** = Pillager Outpost chests (3%, Archery 20); **Starfall Wand** = Legendary-tier Archery Quest (2%, Archery 20).
- **Relics** (Job Level 25 gate, like every Relic; Wither Blade and Warden's Fang are **built** in `config/blueprints.yml`: chests `chests/nether_bridge` and `chests/ancient_city` at 1%, `rune:quests/combat` at 2%): Wither Blade = Nether Fortress chests (1%); Warden's Fang = Ancient City chests (1%); Phoenix Bow = Bastion chests (1%); Ghast Wand = Nether Fortress chests (1%); each also from Legendary-tier Quests of its Job (2%).

## Textures (art direction: `../art-direction.md`, "Combat & Archery")
Drawn by `tools/texture-gen/v3/weapons.py` (weapons) and `runes.py` (Rune logos); export with `python3 tools/texture-gen/export_all.py weapons`. Validated by Alfred on the Design canvas "Rune textures — Combat & Archery" (https://claude.ai/artifact/GGPMHV82CUBN26T9q8WW5S), 2026-12-20.

**Done (batch 1)**
- Swords (`minecraft:item/handheld`): `flint_sword`, `bone_sword`, `ironbound_sword`, `tempered_blade`, `blaze_sword`, `obsidian_blade`, `kingsblade`.
- Bows: `hunters_bow`, `recurve_bow`, `longbow`, `scoped_bow`, `storm_bow`, `skypiercer`, each with `_pulling_0` / `_1` / `_2`. The item definition follows the draw like the vanilla bow (`using_item` + `use_duration`).
- Rune logos: Damage, Attack Speed, Smite, Bane of Arthropods, Blade Orbit, Turret, Multishot, Laser, Arrow Rain, Wither, Allay Squire, Allay Marksman, Allay Medic (Boomerang keeps its logo).
- Item definitions (`items/<id>.json`) for all of the above are in the pack already, even though the weapons and Runes are not built yet. Decided (Alfred, 2026-12-20): keep them. They do nothing until the item exists, and each item's ticket uses them as they are (no new item definition, no change to the exporter). Don't remove them in a review.

**Done (batch 2, design ticket #822, validated on the canvas board "Daggers and Relics", 2026-12-21)**
- Daggers (`minecraft:item/handheld`): `flint_knife`, `fang_dagger`, `shadow_dagger`, `phantom_dagger`. The Flint Knife item uses its texture (it used the `test_dagger` placeholder).
- Combat Relics: `wither_blade`, `wardens_fang`, Fused `oblivion`. Each is animated (6-frame strip + `.png.mcmeta`, frametime 5), like every Relic.
- Archery Relics: `phoenix_bow` (+ `_pulling_0..2`, red-orange feather limbs, flame edge and string) and the `ghast_wand` animation, added with #838.
- The 4 daggers, Wither Blade and Oblivion start from the validated PNGs in `tools/texture-gen/v3/blades_base/`; the final look is made by `blades_polish.py` (batch 3). Warden's Fang and the Archery Relics are copied from the canvas as validated, with no generator yet: redraw them in `tools/texture-gen/` before changing them.

**Done (batch 3, validated on the canvas boards "Swords and daggers polish" and "Crossbows", 2026-12-22)**
- Crossbows (`tools/texture-gen/v3/crossbows.py`): `iron_crossbow`, `repeater`, `siege_crossbow`, each with `_pulling_0..2`, `_arrow` and `_firework`. The item definition follows the vanilla crossbow (`charge_type`, then `using_item` + `crossbow/pull`).
- Light polish of the 9 swords and 4 daggers (`tools/texture-gen/v3/blades_polish.py`): same shapes, clearer materials, and the outline goes all the way round every sword tip.

**Done (batch 4, 2026-12-22, #823)**
- Sunfire's animation (`wands.sunfire_frames`, 6 frames).
- Job icons (sword, bow) in `icons.py`, and the Job page ribbons (Combat red, Archery purple) in `menus.py`.
- Kingsblade, Skypiercer and Starfall Wand have their Blueprint drawings, made by `tools/texture-gen/v3/blueprints.py`.

## XP (Claude's starting values, tuned with time)
- Account Rate: Combat 1.0, Archery 1.0.
- Base XP per kill: passive animals 0.5 · zombie, skeleton, spider, drowned, husk, stray 4 · creeper, big slime 5 · witch, blaze, pillager 6–8 · enderman, guardian, vindicator 10–12 · evoker 20 · ravager 30 · elder guardian 60 · warden 100 · wither 200 · ender dragon 300.
- **Danger Level bonus: XP × (1 + 5% per Danger Level), no cap.**
- Anti-farm: mobs from spawners and repeated kills in a small area give less. Mastery, Quests and Rune Caches follow the XP (Cache chance = XP × 0.05%).
- **Built (kill XP):** Combat and Archery are registered (`content.jobs.CombatJobsModule`, Account Rate 1.0), so the Codex Jobs page shows them as playable. `gameplay.combat.KillXpListener` gives the XP on `EntityDeathEvent`. All numbers: `config/combat.yml` (`combat.kill-xp`).
  - **Job:** the last hit decides. Hit by the player with a sword-like item (Rune sword, dagger, axe, or the vanilla wooden sword) → Combat. Hit by an arrow the player shot → Archery. Fists, tridents and other hits give nothing. Creative gives nothing.
  - **XP:** base XP of the mob type × (1 + 0.05 × Danger Level at the mob) × spawner × repeat. A mob type not in the config gives 0. Small slimes and magma cubes (size under 3) give 0 (their splits would be a farm).
  - **Spawner (small decision):** a mob from a spawner or a Trial Spawner gives **25%**. It is tagged on the mob when it spawns.
  - **Repeat (small decision):** per player, kills within **8 blocks** in the last **60 s**. The first **4** are full, then each kill loses **15%**, down to **10%** (`KillFarmGuard`, memory only).
  - **Extra mob types (small decision):** zombified piglin 4, magma cube 5, wither skeleton 8, ghast 8, plus passive animals cow, pig, sheep, chicken, rabbit at 0.5. Witch, blaze, pillager = 7; enderman, guardian, vindicator = 11.
  - **Fire kills:** a mob killed by a Fire Aspect fire counts for the weapon that lit it (see "Fire Aspect"). Other fires give nothing.
  - **Events:** a kill that gives XP fires `JobActionEvent.kill(…)` (with the kill spot and the weapon), so Rune Caches follow. The kill event also carries the mob type and a `fullXp` flag (false for spawner mobs and repeat kills), so Quests can read them.

## Built: weapon Mastery
- **Built (issue #803):** `gameplay.items.KillMasteryListener` adds every kill to `ToolMastery`. **+1 Capacity every 300 kills** (`tools.mastery.weapon-kills`), up to +75% of the base Capacity.
- **A kill counts its share of a full kill:** spawner multiplier × repeat multiplier (see "XP"). The mob type and the Danger Level change nothing. A kill with no XP (or in Creative) counts nothing.
- **Which weapon:** the one that made the kill (held, shot, Wither wound, Fire Aspect fire or weapon copy). The count goes on that weapon in the inventory. If it left the inventory, nothing counts.
- **Small decision:** axes are tools. Their Mastery counts logs only, never kills.
- **Shown like tools:** no tooltip line (D41-34). The Loadout menu shows the Capacity with Mastery added.

## Alfred's notes (source, 2026-12-20)

Sword
- Attack speed Rune (same as bows).
- Damage Rune (like the bow: Rank 1 +20% damage, Capacity 1; Rank 2 +40%, Capacity 2…).
- Smite, Bane of Arthropods and the like. Same scaling as the Damage Rune.
- For bow and sword, damage is multiplicative: every source multiplies (+100% and +100% on 10 damage = 40). E.g. if damage buffs near the Allay and/or on the player are added.
- Allay Rune: the Allay hits enemies around the player, using the weapon the Rune is installed on, so its effects too, and the weapon's cooldown applies. As if the player hit too.
- Boomerang works on the sword!
- Allay Rune that throws healing potions at its player when not at full health (cooldown 5 s - 4 - 3 - 2 max).
- Bleed Rune (renamed Wither), Legendary: 50% of the damage the mob takes, over 10 s (5% per second). Also for bows. No Rank.
- Rune that plants the bow or sword on the ground: bow = turret, sword = damage in the area. Both with the weapon's effects.
- Maybe a line of daggers: hit ×2 faster but −50% damage?
- Rune that makes a copy of the sword (with its effects) that orbits the player and hits hostile mobs it touches (once per 0.5 s per orbiting sword per mob). Rank = number of swords, evenly spaced. Maybe Uncommon.

Bow
- Attack speed Rune (same as swords).
- Laser Rune: the projectile becomes a laser. No charge time: a cooldown, one click to shoot. A particle laser straight ahead. Epic. Rank = range 15 - 30 - 60 - 200 max. Goes through mobs.
- Multishot: Rank = extra projectiles 1 - 2 - 3 - 4… no limit if possible. Rare probably. Shots go roughly in the same direction as the base projectile.
- Damage Rune (same as sword). Damage is multiplicative.
- Bow Multishot also works when Boomerang is on a tool or sword (otherwise Multishot can be installed but does nothing).
- Allay Rune that shoots hostile mobs around it with the player's bow (same effects).
- Maybe some magic bows that are lasers by default, looking like mage staffs?
- Active Rune: arrow rain on an area; Rank = area size. Arrows use the weapon's Runes (Multishot more arrows, Damage more damage, laser = particles instead of arrows). The edge of the area is visible with particles.
- Rune that plants the bow or sword on the ground (turret / area damage), with the weapon's effects.

## Built: Homing (arrows, lasers)
- **Built:** the Homing Rune for **arrows** (`gameplay.weapons.Homing`, `HomingListener`) and **lasers** (`LaserShot`, `LaserPath`); Rune in `content.runes.HomingRuneModule`. Legendary, bow-like, no Rank.
- The arrows of Arrow Rain and of the Allay Marksman home too (`HomingListener.track`). Their beams stay straight (from the sky, or aimed at the mob).
- **Not built yet:** sword arrows and the bow Turret's arrows do not bend yet. The ghast fireball of the Ghast Wand and Sunfire flies straight.
- **Numbers** (`config/runes.yml`, `homing`): cone 30° (full angle, 15° each side), range 80, turn **6° per tick** (arrows).
- **Arrows:** one tick after a shot, each arrow of the shot (Multishot copies included) picks a target; then one `Heartbeat` beat steers every flying arrow. No target = straight. If the target dies, the arrow picks a new one.
- **Lasers** (Laser Rune bows and wands): the same target pick (`HomingTargets`), from the eyes, never further than the laser's own range.
  - The beam **curves** from the eyes through the middle of the mob, then goes on straight. Total length = the laser's range.
  - It hurts every mob on the curved path. A solid block still stops it.
  - Sunfire's burst and the wand's beam end follow the curved path.
  - Each Multishot beam (Laser Rune) picks its own mob. Multishot on a wand is not built yet.
  - Small decision: the curve is a Bézier curve that leaves along the aim (control point at half the distance to the mob), cut in 1-block segments.
- **Texture:** logo `logo/homing` (an arrow curving into a red target, `tools/texture-gen/v3/runes.py`).

## Built: first Combat weapons
- **Built:** Flint Sword, Bone Sword, Flint Knife (`content.items.CombatWeaponsModule`). All Common; recipes in the same module, in the recipe book at their Combat level (2 / 3 / 2).
- **Flint Sword:** durability 100, built-in Damage +10% (a Trait binding on the `damage` effect, so it multiplies with the Damage Rune). Damage 5 base, shown as 5.5 in the table.
- **Bone Sword:** built-in Smite +20% (a Trait binding on the `smite` effect, so it multiplies with a Smite Rune; only against undead).
- **Flint Knife:** no Trait. Dagger stats and the +10% move speed come from the dagger family.
- **Numbers:** `config/traits.yml` (`flint_sword`, `bone_sword`).
- **Grids (small decision):** Flint Sword `F/F/S` (vertical), Bone Sword `B/B/S` with bone blocks, Flint Knife `F/S`.
- **Textures:** Flint Sword and Bone Sword use their pack textures. The Flint Knife uses the vanilla placeholder model of `test_dagger` until the dagger textures (batch 2) are drawn.
- **Built (2):** Ironbound Sword (Combat 5) and Fang Dagger (Combat 7), both Uncommon, in `CombatWeaponsModule`. Recipes are Upgrades (the Runes carry over).
- **Ironbound Sword:** 500 durability, Capacity +2, no other Trait. Grid `II/WH`: 2 iron ingots, Flint Sword, Reinforced Handle.
- **Fang Dagger:** 15% of melee hits wither: 25% of the hit over 10 s. `FangListener` calls the Wither service (`Withering`) with its own %, so it looks and stacks like the Wither Rune. Grid `EE/KH`: 2 spider eyes, Flint Knife, Reinforced Handle.
- **Numbers:** `config/traits.yml` (`ironbound_sword`, `fang_dagger`).

## Built: first Archery weapons (Hunter's Bow, Recurve Bow, Iron Crossbow)
- **Built:** `content.items.ArcheryWeaponsModule`. Numbers: `config/traits.yml` (`hunters_bow`, `recurve_bow`, `iron_crossbow`).
- **Hunter's Bow** (Common, Archery 2): +10% damage (Trait binding on `damage`, multiplies with the Damage Rune) and built-in **Infinity 25%** (Trait binding on `infinity`, adds to the Infinity Rune, clamped to 100%).
- **Recurve Bow** (Uncommon, Archery 5): +15% Attack Speed (binding on `attack_speed`) and built-in Infinity 40%.
- **Iron Crossbow** (Uncommon, Archery 6): 500 durability, Capacity +2. No other Trait.
- **Grids (small decision):** Hunter's Bow `.SX/SFX/.SX` (3 sticks, 3 string, 1 flint); Recurve Bow `II/BH` (2 iron ingots, Hunter's Bow, Reinforced Handle); Iron Crossbow `III/CH.` (3 iron ingots, vanilla crossbow, Reinforced Handle). The two Upgrades keep the Runes.
- **Textures:** Hunter's Bow and Recurve Bow use their pack textures. The Iron Crossbow uses its pack textures (6 frames).
- Skypiercer (built-in Infinity 100%) is built: see "Built: Legendary Archery weapons".

## Built: Rare Archery weapons (Longbow, Repeater, Scoped Bow)
- **Built:** `content.items.RareArcheryWeaponsModule`. Numbers: `config/traits.yml` (`longbow`, `repeater`, `scoped_bow`). Recipes (small decision grids): Longbow `DD/BG` (2 diamonds, Recurve Bow, Gem Setting), Repeater `RRD/CG.` (2 redstone blocks, diamond, Iron Crossbow, Gem Setting), Scoped Bow `XXX/LSG` (3 string, Echo Lens, spyglass, Gem Setting). Archery 11 / 13 / 14.
- **Longbow:** +25% damage (damage %), arrows +50% speed (effect `arrow_speed`, `ArrowSpeedListener`, applied before Multishot copies the arrow), −15% Attack Speed (a negative `attack_speed` binding; `AttackSpeed` slows the draw), built-in Infinity 55%. Damage does not depend on the speed (Rune bows set it). The Trait text does not list Infinity (two-line limit); the Infinity is built in like the other bows.
- **Repeater:** one reload loads 3 bolts (effect `repeater_bolts`, `RepeaterListener`). The reload uses one arrow (Infinity rolls on it as usual). The extra bolts are counted on the crossbow item (PDC, survives a relog); after each shot the next bolt is loaded back one tick later (the server empties the crossbow after the shot event). The 2nd and 3rd bolts are free and cannot be picked up. A Repeater shot with a firework gets no extra bolts (one rocket per reload). Swapping the Repeater away from the hand mid-way keeps the extra bolts only while the same item stays in that slot.
- **Scoped Bow:** while drawing (main hand), the view zooms and the aimed mob (`Mob`, not an `IgnoredMobs` prop, first thing on the line, so a wall blocks it) glows up to 64 blocks, for that player only (`ScopeListener`, `PrivateDisplays`). Small decisions: the glow is a glowing block display the size of the mob (gold outline, seen through walls), moved to the mob every 2 ticks; the zoom is a movement-speed slow layer of 60% while drawing (`AttributeLayers`, the client narrows its view with the speed), so the player also walks slower while aiming. Everything ends when the draw stops, on quit and on plugin stop.
- **Textures:** Longbow and Scoped Bow use their pack textures (with the 3 pulling frames). The Repeater uses its pack textures (6 frames).

## Built: Epic Archery weapons (Siege Crossbow, Storm Bow)
- **Built:** both Epic, in `content.items.EpicArcheryWeaponsModule`. Archery 19 / 20. Numbers: `config/traits.yml` (`siege_crossbow`, `storm_bow`). Recipes are Upgrades (the Runes carry over), grids are small decisions: Siege Crossbow `BWB/P.P` (2 diamond blocks, Repeater, 2 Abyssal Plates), Storm Bow `BLB/PWP` (2 diamond blocks, lightning rod, 2 Abyssal Plates, Longbow).
- **Siege Crossbow:** its bolts have the vanilla pierce level **127** (effect `pierce`, `gameplay.weapons.Piercing`, `PierceListener`). Multishot's bolts and a bow turret's bolts pierce too.
  - With Homing, a bolt bends to its first mob, then flies straight on (it never turns back).
  - One bolt per reload (it does not keep the Repeater's 3 bolts).
- **Storm Bow:** effect `arrow_lightning` (**15%**, `ArrowLightningListener`), built-in Infinity 70%. Each arrow (Multishot's and a bow turret's too) rolls once where it lands, block or mob.
  - Small decisions: the strike deals **6 HP** to the mob hit and to hostile mobs within **2 blocks**. Never players, Allays, or passive mobs the arrow did not hit. A turret arrow's strike only hurts hostile mobs.
  - No real bolt (no fire, no converted mobs): the Storm armor look (`storm_strike`).
  - The damage is dealt like a laser shot (arrow type, caused by the player): a kill gives Archery XP, Wither works on it.
- **Textures:** Storm Bow uses its pack texture. The Siege Crossbow uses its pack textures (6 frames).

## Built: Legendary Archery weapons (Skypiercer, Starfall Wand)
- **Built:** `content.items.LegendaryArcheryWeaponsModule`. Both unlocked by their Blueprint. Recipes are Upgrades (the Runes carry over), grid (small decision) `NBN/LWB`: 2 netherite blocks, beacon x2, Legendary Core, previous weapon.
- **Skypiercer** (Upgrade of Storm Bow): +25% damage, +15% Attack Speed, arrows +50% speed, 15% lightning, built-in Infinity 100%, arrows never fall. Numbers: `config/traits.yml` (`skypiercer`). The lightning radius and damage are the Storm Bow's.
  - **Arrows never fall** (effect `arrow_no_gravity`, `gameplay.weapons.FlatArrows`): Multishot's arrows and a bow turret's too. Small decisions: an arrow still flying after **10 s** (`traits.arrow_no_gravity.flight_seconds`) is removed; gravity comes back when it lands.
  - The Trait text only lists the lightning and the arrows (two-line limit).
- **Starfall Wand** (Upgrade of Archmage Wand): a normal wand, gold laser, 8 damage, 2.0 shots per second, range 200.
- **Blueprints** (`config/blueprints.yml`): Skypiercer = `chests/pillager_outpost` 3%; Starfall Wand = `rune:quests/archery` 2% (Legendary Archery Quests, so in practice Archery 25). Both need Archery 20.
- **Textures:** pack textures; the Blueprint drawings are made from them.

## Built: Archery Relics (Phoenix Bow, Ghast Wand)
- **Built:** both Legendary, no recipe (`content.items.ArcheryRelicsModule`). Numbers: `config/traits.yml` (`phoenix_bow`, `ghast_wand`).
- **Phoenix Bow:** an arrow shot from the main hand carries a mark. Where it lands (block or mob), every mob within **3 blocks** burns **4 s** (`PhoenixBurstListener`). No fire block is placed, so blocks never burn. Multishot copies carry the mark. Look (fire zone): a flame puff + sound (`phoenix_burst`), then **4 rings** (`ring_count`) grow to the full radius, **3 ticks** apart (`ring_interval_ticks`, about 0.5 s, `phoenix_ring`); while the mobs burn, a few embers rise **every 10 ticks** (`ember_interval_ticks`, `phoenix_embers`). Numbers in `traits.phoenix_bow`. Delayed steps use `runTaskLater` (a few per arrow, no repeating task).
- **Ghast Wand:** a normal wand (`WandListener` fires the laser, range **100**). `GhastFireballListener` counts the laser shots per player; **every 3rd** also throws a ghast fireball (power 1, not incendiary). The explosion never breaks a block and never hurts the thrower.
- **Loot (`config/blueprints.yml`):** Phoenix Bow = the 4 Bastion chests (1% each, Archery 25); Ghast Wand = Nether Fortress chests (`chests/nether_bridge`, 1%, Archery 25); both 2% from Legendary Archery Quests (`rune:quests/archery`).
- **Relic particles:** `RelicLooks.PHOENIX_BOW` (embers, rare lava) and `GHAST_WAND` (soul fire, rare smoke).
- **Textures:** Phoenix Bow and Ghast Wand use their pack textures, both animated like every Relic (6 frames, frametime 5). The Phoenix Bow idle texture and its 3 pulling frames are each animated (flames run along the bow); the Ghast Wand's tear glows and its tentacles sway. Validated by Alfred on the canvas board "Archery Relics", 2026-12-21. The PNGs are copied as validated; their generator is not in `tools/texture-gen/` yet.
- **Stats:** from the Rarity tables (`tools.yml`), so the Ghast Wand shoots 2.0 per second (Legendary wand).
- **Sunfire** (Fused, `content.items.SunfireModule`): **built.** A Legendary **wand** (never a bow) with both Traits. The laser has range **100** (`traits.sunfire.range`). The Phoenix burst (same numbers, same listener) is on the **first mob the laser hits**, else where the laser stops (`WandShotEvent`). **Every 3rd shot** also throws a ghast fireball (`GhastFireballListener`, same rules as the Ghast Wand). **10 · 1.5** = the Legendary wand (8 · 2.0) with +25% damage and −25% Attack Speed (`damage_percent`, `attack_speed_penalty`). Recipe (Archery 25, small decision): `NBN / PCG / BC_` = Phoenix Bow + Ghast Wand + 2 Legendary Cores + 2 netherite blocks + 2 beacons. Particles: `RelicLooks.SUNFIRE` (flames, rare soul fire). Texture: the pack's `sunfire` wand (no animation yet, see "Still to draw").

## Built: Rare Combat weapons (Tempered Blade, Blaze Sword, Shadow Dagger)
- **Built:** all three Rare, in `content.items.RareCombatWeaponsModule`. Recipes are Upgrades (the Runes carry over), in the recipe book at Combat 11 / 12 / 13. Numbers: `config/traits.yml` (`tempered_blade`, `blaze_sword`, `shadow_dagger`).
- **Tempered Blade:** +15% Attack Speed, a Trait binding on the `attack_speed` effect (adds to the Attack Speed Rune). Grid `DD/WG`: 2 diamonds, Ironbound Sword, Gem Setting.
- **Blaze Sword:** built-in Fire Aspect I, a melee hit sets the mob on fire for **4 s** (`gameplay.weapons.Burning`, never shortens a longer fire; see "Fire Aspect" under "Decisions"). Grid `RR/WD/G `: 2 blaze rods, Bone Sword, 1 diamond, Gem Setting.
- **Shadow Dagger:** **×2 damage from behind** through `WeaponDamage`'s type-specific damage % pipeline, so it multiplies with other damage % sources. "Behind" (small decision) = the player looks the way the mob faces, within **60°** (`behind_angle`), horizontal only. Turret and Allay Squire copy hits do not get the bonus: the damage pipeline skips copy hits. Grid `II/KD/G `: 2 ink sacs, Fang Dagger, 1 diamond, Gem Setting.
- **Textures:** pack textures (`tempered_blade`, `blaze_sword`, `shadow_dagger`).

## Built: Epic Combat weapons (Obsidian Blade, Phantom Dagger)
- **Built:** both Epic, in `content.items.EpicCombatWeaponsModule`. Recipes are Upgrades (the Runes carry over), Combat 18 / 20. Numbers: `config/traits.yml` (`obsidian_blade`, `phantom_dagger`).
- **Obsidian Blade:** Unbreaking 95% (adds to the Unbreaking effect) and −20% Attack Speed (a negative `attack_speed` binding, 1.6 → 1.28). Grid `AWA/D D`: 2 Abyssal Plates, Tempered Blade, 2 diamond blocks.
- **Phantom Dagger:** a kill makes the player **invisible 3 s** (`PhantomListener`). Grid `MAM/DKD`: 2 phantom membranes, Abyssal Plate, Shadow Dagger, 2 diamond blocks.
  - Small decisions: any mob counts (also one that gives no XP). A weapon copy kill (Turret, Allay Squire, Blade Orbit) and a kill by its Wither wound count too (Q45).
  - Invisibility is the vanilla effect: armor and the held item still show to players.
  - "Mobs lose track": mobs within **32 blocks** (`radius`) drop the player as a target, and no mob can target them until the 3 s end. Attacking does not end it. A new kill restarts the 3 s.
  - Look: `phantom_cloak` preset (a smoke puff and a soft sound).
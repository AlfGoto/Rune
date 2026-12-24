# Laser Rune and wands

Part of `../combat-archery.md`. Numbers live in config.

- **Laser Rune** (bow-like, Epic, Alfred's notes). The bow shoots a straight particle beam instead of an arrow: **no draw**, one click, then a cooldown. The beam goes through mobs. Range by Rank **15 / 30 / 60 / 200**, Max Rank 4.
- **Q14. Laser numbers.** **100% damage** of a fully drawn arrow to every mob on the beam. Cooldown **1 s**, shortened by Attack Speed. **Allays are never hit** (they are the player's helpers).
  - Code: `gameplay.weapons.LaserShot` (shared, wands reuse it): ray from the eyes, stops at the first solid block, hits every `Mob` on the line (each mob's box is **0.4 block bigger on every side**, so the beam is forgiving), damage with the arrow damage type (caused by the player). Beam = dust particles (about 2 per block, at most 400), preset `laser`.
  - `content.runes.LaserRuneModule`: Epic, `BOW_LIKE`, Max Rank 4, config `runes.laser` (`range-1..4` = 15 / 30 / 60 / 200, `cooldown-seconds` 1). Cooldown = `cooldown-seconds` / Attack Speed multiplier (+100% = 0.5 s); `CooldownService` key `laser`.
  - **Trigger (small decision):** a plain right-click with a Rune bow or crossbow that has the Laser Rune fires the beam and cancels the vanilla use (no draw, no crossbow loading). Sneak + right-click stays for Active Runes (Q6). Damage = weapon damage with the damage % of the main-hand weapon (`WeaponDamage.apply`). Mobs only, never players.
  - Arrow Rain (see Q15/Q16), the Allay Marksman and the Turret also shoot beams. A wand does nothing with the Laser Rune (`LaserRuneModule` skips `ToolKind.WAND`).
- **Wands**: `ToolKind.WAND` (bow-like, `BOW_LIKE` Fit, base item = blaze rod, no vanilla use; `Triggers.isBowLike` knows it, so Active Runes fire on sneak + right-click). `content.items.WandsModule` registers the 4 wands, their Archery 4 / 8 / 12 / 18 recipes (each an Upgrade of the one before) and `WandListener`.
  - **Right-click fires `LaserShot`** (no draw; sneak + right-click stays for Active Runes). Damage = the wand's damage with the damage % of its Runes (`WeaponDamage.apply`). Wait between shots = 1 / base Attack Speed, shortened by the Attack Speed Rune (`LaserShot.cooldownSeconds`, `CooldownService` key `wand_laser`).
  - **Numbers:** damage 4 / 5 / 6 / 7 and Attack Speed 1.0 / 1.25 / 1.5 / 1.75 in `config/tools.yml` (`wand-damage-by-rarity`, `wand-attack-speed-by-rarity`, 5 values: Legendary 8 / 2.0 is the Starfall Wand). Range 15 / 30 / 60 / 100 (Legendary 200) in `config/traits.yml` (`traits.wand.range_<rarity>`): it is the value of the wand's Trait effect `wand_laser`.
  - **Colour:** each Rarity has a preset `wand_laser_<rarity>` in `EffectPresets` (white, green, aqua, light purple, gold), same beam as the `laser` preset.
  - **Recipe grids (small decisions):** Apprentice = amethyst shard, stick, blaze rod on a diagonal. Adept = 2 amethyst shards + Apprentice + Reinforced Handle. Arcane = 2 diamonds + Adept + Gem Setting. Archmage = 4 diamond blocks + 2 Abyssal Plates + Arcane.
  - **Durability (small decision):** each shot costs 1 durability (less with Unbreaking); the last shot leaves the wand Broken (0), and a Broken wand does not fire.
  - **Laser kills give Archery XP:** `KillXpListener` sees a laser hit (arrow damage type, caused by the player) and credits the held weapon (wand or bow), same for the Laser Rune.
  - Bow-like Runes that only act on arrows fit a wand and do nothing there. Multishot does work on a wand: `wand-multishot.md`.
- **Laser colour:** the Rarity colour of the tooltip. The Laser Rune is Epic → **light purple**. Wands use the colour of their own Rarity.
- **Q22. The Laser Rune does nothing on a wand** (allowed, useless).
- **Q13. Laser + Multishot = several lasers**, one per extra projectile, almost parallel. Multishot Rank N + Laser = N+1 beams. `LaserRuneModule` fires them all with `LaserShot.fireFan` (the base beam, then one per `Multishot.extra`, turned by `Multishot.yawOffset`). Small decisions: **0.8°** per pair (config `runes.laser.multishot-spread-degrees`); one cooldown for the whole click; each beam hurts a mob on its own (hit delay reset), so a mob on all beams takes N+1 hits.

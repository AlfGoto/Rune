# Turret: lasers, wands, homing arrows

Alfred, 2026-12-23 (#1033). The Turret itself: `../combat-archery.md`, Q7 and Q44.

## Decided

- **Laser Rune:** a bow or crossbow turret shoots **beams**, never arrows. Range, colour and cooldown of the Laser Rune (cooldown shortened by Attack Speed).
- **Only mobs the beam can reach** are picked (in sight, and within the Laser's range).
- **Multishot + Laser:** one beam per **different** mob.
- **Wands:** a wand can be a turret. It shoots its own beam (its range, Rarity colour and Attack Speed). The Laser Rune and Multishot do nothing on it.
- **Homing:** the turret's arrows bend like the player's arrows.
- Weapon Traits work on the beams (`CopyShotEvent`).
- Beams hurt **hostile mobs only**, with no knockback.
- Area (16 blocks), ring, duration and cooldown of the turret: unchanged.
- **The sword slash is only for sword turrets.** Turret arrows have their own look (bow sound, a few sparks). Turret beams only have the beam's look. The puff when a turret is placed or removed is the same for all.

## Small decisions (can be tuned)

- `bow-attack-speed-multiplier` applies to beams too.
- A beam goes through mobs, so one beam can hurt several hostile mobs on its line.
- A wand turret costs no wand durability, like a bow turret costs no arrow.
- A wand turret shows the wand standing, like the sword and the bow.
- A Repeater turret is unchanged (one shot per action).

## Code

- `CopyShotPlan` (`content.runes`): beams or arrows, look, range, speed. Shared with the Allay Marksman.
- `TurretShots`: one action of a bow-like turret.
- `WeaponCopies.beamNoKnockback`: the beam that pushes nothing.

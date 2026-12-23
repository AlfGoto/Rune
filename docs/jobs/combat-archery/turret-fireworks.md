# Crossbow turret with firework rockets

Alfred, 2026-12-23 (#1034). The Turret itself: `../combat-archery.md`, `turret-laser.md`. Rocket damage: `crossbow-fireworks.md`.

## Decided

- **When it is placed**, a crossbow turret looks for a rocket: the one **loaded** in the crossbow, else the one in the **off-hand**. Found: it shoots copies of it (same stars, same flight duration) until it ends. None: bolts.
- **It uses no rockets.** The loaded rocket and the off-hand stack do not change.
- The rocket flies straight at the mob and explodes on it.
- Same as the player's rockets: damage from the crossbow and the Damage Rune, Wither, Fire Aspect, Archery XP. All read the **turret's weapon copy**, never the held item.
- Multishot: one rocket per **different** mob.
- Laser Rune: beams, no rocket.
- A rocket with no star deals no damage (vanilla).
- Never the sword slash.
- Arrow Rain and the Allay Marksman keep shooting bolts.

## Small decisions

- **A blast only hurts hostile mobs**, like every turret shot. Never the owner, players or animals.
- **The click that places or removes a rocket turret never fires the loaded rocket.** A loaded bolt still fires on that click.
- **Every rocket of one volley counts** on a mob several blasts reach, like the player's Multishot.
- The turret's rockets do not bend with Homing.
- Speed: `runes.turret.rocket-speed` (1.6, a vanilla crossbow shot).
- Look: crossbow shot, rocket launch, a little smoke at the muzzle.
- Weapon Traits that act on arrows or beams do nothing on rockets.

## Code

- `CopyShotPlan.rocketOf` / `withRocket`: which rocket, never with a beam.
- `WeaponCopies.shootRockets`: one rocket per target, carrying the copy.

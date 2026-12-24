# Multishot on wands

Issue #1088. **Multishot adds beams on every wand:** one extra beam per Rank.

- **Beams:** a small **round cone** (up, down, left, right), not a flat line. The first beam goes exactly where the player looks. (Laser + Multishot on a bow stays a flat fan, Q13.)
- **Damage:** full on each beam. A mob on several beams takes every hit.
- **Homing:** each beam picks its own mob.
- **Unchanged:** a wand Turret, Arrow Rain and the Allay Marksman keep their own rules.

## Small decisions

- **Spread:** rings of 8 beams: right, left, up, down, then the diagonals. Ring 1 is **1°** from the aim, each ring 1° wider, never more than **4°** (config `runes.multishot.wand-step-degrees`, `wand-max-degrees`).
- **One shot:** one cooldown and one durability, however many beams.
- **Ghast Wand and Sunfire fireball:** counted per shot, not per beam. One fireball at most.
- **Sunfire burst:** one where each beam lands. Beams that land within 1 block of each other burst once (fire does not stack).

## Code

- `content.items.WandBeams`: number, range and spread of the beams of a wand shot. Change them there (Shotgun).
- `Multishot.cone`: the cone, shared (arrows next).
- `LaserShot.fireCone`: one beam per direction of the cone.
- `WandShotEvent`: fired once per shot, with all its beams.

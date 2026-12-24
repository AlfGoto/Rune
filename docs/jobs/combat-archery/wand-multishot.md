# Multishot on wands

Issue #1088. **Multishot works on every wand:** one extra beam per Rank.

- **Beams:** the same narrow fan as Laser + Multishot on a bow (Q13). Same spread (`runes.laser.multishot-spread-degrees`).
- **Damage:** full on each beam. A mob on several beams takes every hit.
- **Homing:** each beam picks its own mob.
- **Unchanged:** a wand Turret, Arrow Rain and the Allay Marksman keep their own rules.

## Small decisions

- **One shot:** one cooldown and one durability, however many beams.
- **Ghast Wand and Sunfire fireball:** counted per shot, not per beam. One fireball at most.
- **Sunfire burst:** one where each beam lands. Beams that land within 1 block of each other burst once (fire does not stack).

## Code

- `content.items.WandBeams`: number, range and spread of the beams of a wand shot. Change them there (Shotgun).
- `LaserShot.fireFan`: the fan, shared with the Laser Rune.
- `WandShotEvent`: fired once per shot, with all its beams.

# Multishot: a round cone

Issue #1097. **The extra shots go in every direction**, not only left and right. The base shot stays exactly in the middle.

- **Everything that shoots a fan:** bow and crossbow arrows, firework rockets, Laser Rune beams, wand beams, the Allay Marksman.
- **Not changed:** the bow Turret (one different mob per arrow), Boomerang (its copies go to other blocks or mobs; the ones with no mob still fly side by side).

## Small decisions

- **Shape:** a sunflower spiral. Evenly filled from 1 extra shot to many.
- **Turn:** each volley turns the spiral by a random angle, so two volleys never look the same. The old random up / down wobble (`pitch-jitter-degrees`) is gone.
- **Width** (from the aim to the outer shot), as wide as before:

| Shots | Wider by | Config |
|---|---|---|
| Arrows, rockets, Allay Marksman arrows | 2.4° per 2 extra shots | `runes.multishot.spread-degrees` |
| Laser Rune, Allay Marksman lasers | 0.8° per 2 extra shots | `runes.laser.multishot-spread-degrees` |
| Wands | 1° per 8 extra beams, never more than 4° | `runes.multishot.wand-step-degrees`, `wand-max-degrees` |

## Code

- `Multishot.cone(aim, count, degrees, turn)`: the directions of the extra shots. `Multishot.coneDegrees` gives the width, `Multishot.randomTurn` the turn.

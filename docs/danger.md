# Danger Level

**One number for a spot.** Decided in D30–D33 (`docs/rework-1.1.md`). Code: `gameplay.danger.DangerLevel`.

## Rule

`Danger Level = distance part + night part`

- **Distance part** = blocks from the world spawn (x and z only) / `blocks-per-level` × the dimension's curve.
- **Dimension curve:** Nether steeper, End = Overworld.
- **Night part** = `night-bonus`, only if all true:
  - Overworld,
  - night (world time 13000 to 23000),
  - **not underground**.
- **Underground** (small decision) = sky light at the spot ≤ `underground-sky-light`. Read through `WorldProbe.skyLightAt`.
  - It is only reported when it blocks a night bonus (Overworld, night). By day or in the Nether it is always "no".

## Config (`config/danger.yml`)

| Key | Value | Meaning |
|---|---|---|
| `danger.blocks-per-level` | 200 | Blocks from spawn per 1 level (Overworld) |
| `danger.curve.overworld` | 1.0 | Distance multiplier |
| `danger.curve.nether` | 4.0 | Steeper: from 1000 blocks, at least 2x the Overworld at night |
| `danger.curve.end` | 1.0 | Same as the Overworld |
| `danger.night-bonus` | 5 | Added at night in the Overworld, not underground |
| `danger.underground-sky-light` | 0 | Sky light at or below = underground |

## Command

`/rune danger` prints the total and its parts: distance part, dimension, night bonus yes/no (and "underground" when it blocks the night bonus).

## Still open

D30–D33 stay open until built: mob stats, mob types per Danger Level, speed cap.

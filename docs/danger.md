# Danger Level

**One number for a spot.** Decided in D30–D33 (`docs/history/rework-1.1.md`). Code: `gameplay.danger.DangerLevel`.

## Rule

**Danger is everywhere.** A new player at the spawn must play safe, at least for the first hour. So every spot has a flat **base**, even at spawn, by day, underground.

- The base is **flat**: it never grows or drops with playtime or the player's progress (mobs never scale with the player). The player gets stronger, the world does not get easier.
- **Target (Alfred): mobs are much stronger by default. At the spawn, by day: ×2 health and ×2 damage.**

`Danger Level = base + distance part + night part`

- **Base** = 20 in the Overworld and the End, 50 in the Nether.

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
| `danger.base.overworld` | 20 | Flat base, everywhere |
| `danger.base.nether` | 50 | Flat base. With curve 4.0 and night +5: Nether ≥ 2x Overworld at night everywhere |
| `danger.base.end` | 20 | Flat base |
| `danger.blocks-per-level` | 200 | Blocks from spawn per 1 level (Overworld) |
| `danger.curve.overworld` | 1.0 | Distance multiplier |
| `danger.curve.nether` | 4.0 | Steeper |
| `danger.curve.end` | 1.0 | Same as the Overworld |
| `danger.night-bonus` | 5 | Added at night in the Overworld, not underground |
| `danger.underground-sky-light` | 0 | Sky light at or below = underground |

## Command

`/rune danger` prints the total and its parts: base, distance part, dimension, night bonus yes/no (and "underground" when it blocks the night bonus).

## Mob stats (D30, D31, D32 stats + speed cap) ***(built)***

Code: `MobBoostListener` on `CreatureSpawnEvent` (`MobBoostModule`), maths in `MobStats`.

- Hostile mobs (`Enemy`, not bosses) get a boost **once, at spawn**, from the Danger Level at their spawn spot. Nothing runs per tick.
- One `AttributeLayers` layer (`danger_boost`) per stat, so it never stacks twice.
- Boost = `Danger Level x per-level`, as a `MULTIPLY_SCALAR_1` amount (health 0.05, damage 0.05, speed 0.01 per level; decided by Alfred, speed is a small decision).
- **Speed cap:** final speed never above a **baby zombie** (0.345 = 0.23 x 1.5). A mob already faster in vanilla is left alone.
- Config: `danger.mob-stats.*` in `config/danger.yml`.

### Result table (Alfred)

| Spot | Danger Level | Health and damage |
|---|---|---|
| Spawn, by day | 20 | ×2 |
| Spawn, at night | 25 | ×2.25 |
| 1,000 blocks, by day | 25 | ×2.25 |
| 1,000 blocks, at night | 30 | ×2.5 |
| Nether, spawn | 50 | ×3.5 |
| Nether, 1,000 blocks | 70 | ×4.5 |

A vanilla zombie has 20 HP, so near the spawn by day it has 40.

## Mob types (D33) ***(built)***

Code: same `MobBoostListener` (one `CreatureSpawnEvent` listener), maths in `MobTypes`.

- A **natural** hostile spawn (`Monster`, not in water, not already a table mob) can be **swapped** for a mob of the table. Never an extra spawn: the event is cancelled and one mob is spawned in its place, so the count is unchanged.
- The new mob fires its own spawn event (reason `CUSTOM`, never swapped again) and gets the stat boost there.
- Roll: `swap-chance` (0.15), then a weighted pick among the types unlocked in this dimension at this Danger Level.
- **Thresholds are above the base + night bonus** (Overworld > 25, Nether > 50, End > 20), so the spawn is vanilla only, even at night. A test checks it.

| Mob | Dimension | Min Danger Level | Weight | About |
|---|---|---|---|---|
| Pillager | Overworld | 26 | 4 | 1,200 blocks |
| Vindicator | Overworld | 30 | 3 | 2,000 blocks |
| Evoker | Overworld | 40 | 1 | 4,000 blocks |
| Ravager | Overworld | 50 | 1 | 6,000 blocks |
| Piglin Brute | Nether | 60 | 1 | 500 blocks |
| Pillager | End | 30 | 1 | 2,000 blocks |
| Vindicator | End | 40 | 1 | 4,000 blocks |

Config: `danger.mob-types.*` in `config/danger.yml` (small decision: all values can be tuned).

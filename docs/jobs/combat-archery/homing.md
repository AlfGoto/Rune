# Homing

Part of `../combat-archery.md`. Numbers live in config.

- **Homing** (Alfred, 2026-12-20). Legendary, no Rank, **bow-like**.
  - **Homing never adds a projectile** (Alfred, 2026-12-24). It only changes the direction of each beam, arrow or rocket that is already fired. More projectiles come from Multishot.
  - **Every projectile of the bow bends to hit an enemy:** arrows, Multishot's extra ones, sword arrows (Sword Arrow). **A laser beam bends too.**
  - Weapon copies carry it (Q45): a bow turret, Arrow Rain and the Allay Marksman shoot homing arrows too.
  - Claude's small decisions (can be tuned): each projectile picks the **hostile mob closest to its own flight line**, in a 30° cone ahead, up to 80 blocks (Alfred: Legendary, it can be very strong; capped at 80 for performance), in line of sight; Multishot's projectiles pick different mobs when there are enough; no target = flies straight as usual. Turn speed is limited, so it curves (no instant turn). A laser beam curves through its target, then goes on to its full range.

## How it works

- the Homing Rune for **arrows** (`gameplay.weapons.Homing`, `HomingListener`) and **lasers** (`LaserShot`, `LaserPath`); Rune in `content.runes.HomingRuneModule`. Legendary, bow-like, no Rank.
- The arrows of Arrow Rain and of the Allay Marksman home too (`HomingListener.track`). Their beams stay straight (from the sky, or aimed at the mob).
- **Straight:** sword arrows do not bend. The ghast fireball of the Ghast Wand and Sunfire flies straight.
- **Numbers** (`config/runes.yml`, `homing`): cone 30° (full angle, 15° each side), range 80, turn **6° per tick** (arrows).
- **Arrows:** one tick after a shot, each arrow of the shot (Multishot copies included) picks a target; then one `Heartbeat` beat steers every flying arrow. No target = straight. If the target dies, the arrow picks a new one.
- **Lasers** (Laser Rune bows and wands): the same target pick (`HomingTargets`), from the eyes, never further than the laser's own range.
  - The beam **curves** from the eyes through the middle of the mob, then goes on straight. Total length = the laser's range.
  - It hurts every mob on the curved path. A solid block still stops it.
  - Sunfire's burst and the wand's beam end follow the curved path.
  - Each Multishot beam (Laser Rune, wands) picks its own mob.
  - Small decision: the curve is a Bézier curve that leaves along the aim (control point at half the distance to the mob), cut in 1-block segments.
- **Texture:** logo `logo/homing` (an arrow curving into a red target, `tools/texture-gen/v3/runes.py`).

# Homing target

- **You need to:** pick the mob a Homing projectile bends to.
- **Use:** `HomingTargets.pick(from, direction, maxRange, claimed)` (`gameplay.weapons`): the hostile mob closest to the flight line, in the Homing cone, in line of sight. Used by homing arrows and lasers; `claimed` = the targets of the other projectiles of the shot.
- **Never:** Your own cone or line-of-sight check.

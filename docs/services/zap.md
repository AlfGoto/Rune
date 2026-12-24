# Zap targets

- **You need to:** pick the hostile mobs near a point (Zap, turrets, orbits).
- **Use:** `ZapTargets.hostilesNear(from, radius, count)` (`gameplay.zap`): hostile mobs only, nearest first. Look: the `allay_guardian` preset (arc + crackle), fired once per target with the target's block in `blocks`.
- **Never:** Your own entity scan or arc particles.

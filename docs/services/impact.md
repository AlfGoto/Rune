# Crash into the ground

- **You need to:** crash into the ground: hurt the mobs around, with the look.
- **Use:** `Impact.strike(player, effectId, from, at, radius, damage, hurts)` (`gameplay.impact`): `hurts` = `ZapTargets::isTarget` (hostile only, Ground Slam) or `LaserShot::isTarget` (every mob, Dive Bomb), not a melee hit, no block broken. It fires `EffectUsedEvent.fireAlong` with path = `from`, `at` (the preset reads the fall height).
- **Never:** Your own area damage loop.

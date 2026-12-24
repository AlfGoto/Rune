# Damage over time

- **You need to:** deal damage over time to a mob.
- **Use:** `Withering.wither(mob, player, total, seconds)` (`gameplay.weapons`): one wound per call, wounds stack, one loop (1 per second) for every mob. Look: the `wither` preset.
- **Never:** `runTaskTimer` per hit, your own damage loop.

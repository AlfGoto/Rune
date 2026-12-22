# Glide speed

- **You need to:** push a glider with a rocket, or know a player's speed bonus.
- **Use:** `GlideSpeed` (`gameplay.agility`): `rocket(player, firework, factor)` (1 = a normal rocket; the speed bonus is added for you, the strongest rocket counts), `GlideSpeed.bonus(player)`. Needs `GlideSpeedModule` in `dependsOn()`. Rule: `docs/jobs/agility/faster-gliding.md`.
- **Never:** call `setVelocity` on a gliding player yourself. Call `GlideSpeed.rocket(...)` instead.

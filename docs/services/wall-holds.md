# Wall holds

- **You need to:** treat a wall held with Wall Climb as a ladder. `isClimbing()` says no there: the ladder is only in the player's own game.
- **Use:** `WallHolds` (`gameplay.playerrunes`): `holding(player)` = on a wall right now. `start(player)` / `end(player)` are for Wall Climb only. Needs `PlayerRunesModule` in `dependsOn()`. Who asks today: Double Jump (Space climbs), Ground Slam (sneak stays) and Agility XP (off the ground, it is climbing). A new feature that does something else on a ladder must ask too. Rule: `docs/jobs/agility/wall-climb.md`.
- **Never:** keep your own set of climbers, or trust `isClimbing()` alone.

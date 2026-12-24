# Job actions

- **You need to:** count something that is a Job action (Quests, Caches): block, kill, movement, catch.
- **Use:** Listen to `JobActionEvent`. A kill fires `JobActionEvent.kill(…)` (kill spot, weapon; `gameplay.combat.KillXpListener`). Movement fires `JobActionEvent.movement(…)` (mode, distance, one per group of blocks; `gameplay.agility`): count `distance()`, not events, and only when `fullXp()`. A catch in a Fishing Spot fires `JobActionEvent.caught(…)` (`gameplay.fishing`): `caught()` = item, Rarity, junk, spot family; it never drops a Cache.
- **Never:** Re-checking natural blocks yourself, a `PlayerFishEvent` handler to count catches.

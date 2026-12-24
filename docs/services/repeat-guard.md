# Repeat guard

- **You need to:** give less XP for staying in one spot.
- **Use:** `RepeatGuard` (`gameplay.jobs`): `record(player, location, now)` returns the XP multiplier; `Rules` = radius, memory, free count, step, floor.
- **Never:** Your own list of recent spots.

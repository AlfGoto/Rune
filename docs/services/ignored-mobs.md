# Prop mobs

- **You need to:** spawn a prop mob every system must ignore, or pick / count mobs yourself.
- **Use:** `IgnoredMobs.mark(entity)` when you spawn it; **every** place that picks, buffs, counts or shows mobs asks `IgnoredMobs.isIgnored(entity)` (`gameplay.combat`). Already used by both `ZapTargets`, `ZapEffect`, `LaserShot`, `LifeSight`, `Boomerang`, Phoenix Burst, Combat Relics, Fang, Wither, Gaze Freeze, `KillXpListener`, `MobBoostListener`. A new mob picker must use it.
- **Never:** Your own tag, a type check for Shulker.

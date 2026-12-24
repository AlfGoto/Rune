# Rewardless mobs

- **You need to:** spawn a real mob whose kill pays nothing (no Job XP, Cache or loot).
- **Use:** `RewardlessMobs.mark(entity)` (`gameplay.combat`) when you spawn it. Kill XP and Kill loot skip it. Vanilla drops and XP are yours to clear (see `AltarListener`). Runes still hit it.
- **Never:** `IgnoredMobs` for a mob players fight.

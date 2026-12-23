# Every hit counts

Alfred, 2026-12-23.

**The problem:** after a hit, Minecraft ignores the next ones for half a second (a stronger one only counts for the difference). So a mob could take 2 full hits a second at most. Daggers lost half their damage, Attack Speed stopped helping, Multishot arrows on one mob counted once, and Zap ate the player's own hits.

**The rule:** a hit of a player, or of their Runes, on a mob always counts in full: melee, arrows, bolts, lasers, Zap, Turret, Blade Orbit, Allays, Wither.

## Small decisions

- **Weak clicks keep the vanilla delay:** a swing with the attack bar at 90% or less. Spamming clicks gives nothing more than before.
- **Players keep the vanilla delay** (PvP is unchanged).
- **Other damage keeps it too:** lava, fire, falls, other mobs.
- **Multishot:** every arrow, bolt or rocket that touches the same mob counts.
- **Arrow Rain:** several arrows or beams that fall on the same mob all count.
- **Boomerang:** the first mob takes the hit of the way out and the one of the way back, as decided in Q17.

## Code

`gameplay.weapons.HurtDelay`. A new Rune or weapon has nothing to do: **never call `setNoDamageTicks` in a feature.**

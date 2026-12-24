# Weapon fire

- **You need to:** set a mob on fire from a weapon.
- **Use:** `Burning.ignite(mob, player, perSecond, weapon)` (`gameplay.weapons`): N damage a second, restarts, never stacks, fire kills count for `weapon`. A Trait gets it by binding the effect `fire_aspect` (the Blaze Sword). Phoenix fire is plain `setFireTicks`.
- **Never:** `setFireTicks` for weapon fire, a second fire loop.

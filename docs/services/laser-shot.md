# Laser shot

- **You need to:** fire a laser.
- **Use:** `LaserShot.fire(player, effectId, range, damage)` (`gameplay.weapons`): beam from the eyes (straight, or bent by Homing: `LaserPath`), stops at the first solid block, hurts **every** mob on its path (`LaserShot.isTarget`: never players, Allays, `IgnoredMobs`; arrow damage type, so the melee % is not applied twice), returns the end and the hits, fires `EffectUsedEvent.fireAlong` (path = the beam's points, center = end, radius = length). Several beams in one shot: `LaserShot.fireCone(…, extra, stepDegrees, maxDegrees)` (small round cone, one Homing target each). The colour is the preset of `effectId` (`laser` = Epic light purple; a wand adds a preset in its Rarity colour). Cooldown: `LaserShot.cooldownSeconds(base, attackSpeedPercent)` + `CooldownService`. Damage: weapon damage through `WeaponDamage.apply`.
- **Never:** Your own ray trace, your own beam particles, `target.damage(amount, player)` (melee cause).

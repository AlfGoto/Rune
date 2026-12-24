# Piercing arrows

- **You need to:** make arrows go through mobs.
- **Use:** `Piercing.apply(arrow, sources)` (`gameplay.weapons`): the `pierce` effect total = vanilla pierce level. Player shots: `PierceListener`; weapon copies get it in `WeaponCopies.shoot`.
- **Never:** Your own `setPierceLevel`.

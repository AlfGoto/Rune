# Which weapon shot a projectile

- **You need to:** know the weapon behind an arrow, a bolt, a Rune crossbow's firework rocket or a thrown Rune trident, or the damage it deals.
- **Use:** `ctx.get(ShotWeapon.class)` (`gameplay.weapons`): `weaponOf(projectile)` (the weapon as it was at the shot, empty for a vanilla or gliding rocket and a vanilla trident), `damageOf(projectile)`. A new projectile you spawn: `remember` (and `rememberWeapon` for a rocket). Needs `WeaponsModule` in `dependsOn()`.
- **Never:** `arrow.getWeapon()` in a new listener (rockets have none), or your own tag on a rocket.

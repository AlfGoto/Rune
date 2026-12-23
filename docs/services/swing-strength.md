# How strong a melee swing was

- **You need to:** scale something by the attack bar (0 to 1) in a damage event.
- **Use:** `ctx.get(SwingStrength.class).of(player, target)` (`gameplay.weapons`). It gives 1 for a hit that is no swing (a thrown weapon, a zap). A weapon copy hit is always full strength: check `WeaponCopies.isCopyHit()` first. Needs `WeaponsModule` in `dependsOn()`.
- **Never:** `player.getAttackCooldown()` in a damage event. The game empties the bar before the damage, so it is almost 0 there (and MockBukkit skips the test without a word).

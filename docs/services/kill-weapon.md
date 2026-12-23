# Which weapon made a kill

- **You need to:** know the weapon behind a mob's death (its Runes, its Job).
- **Use:** `ctx.get(KillWeapon.class).of(mob, killer)` (`gameplay.combat`) in an `EntityDeathEvent`. It gives the weapon (of the shot, the Turret, the Allay, the wound or the fire) and `ranged` (Archery, else Combat). Its Runes: `ToolLoadout.sources(kill.weapon(), killer)`. Needs `CombatXpModule` in `dependsOn()`.
- **Never:** `killer.getInventory().getItemInMainHand()` on a kill.

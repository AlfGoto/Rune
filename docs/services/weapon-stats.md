# Weapon stats

- **You need to:** know or change the total damage or Attack Speed of a weapon.
- **Use:** `WeaponStats.of(toolStats, sources)` (`gameplay.weapons`): `damage()` and `attackSpeed()`. The one place that computes them: melee hits, shots, lasers, Boomerang and weapon copies (`WeaponCopy.stats()`) all read it. For a weapon that hits, `WeaponAttributes` writes them on the item as vanilla attributes at every redraw, so **the game applies them and its "When in Main Hand" tooltip shows them**. A new weapon or Rune has nothing to do: bind `damage` or `attack_speed`. Effects that depend on the target (Smite) are not in the total.
- **Never:** Writing `ATTACK_DAMAGE` / `ATTACK_SPEED` on an item or a player yourself (it would count twice), a tooltip fix or a tooltip test per weapon.

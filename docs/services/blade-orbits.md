# Orbiting swords

- **You need to:** make swords orbit something.
- **Use:** `BladeOrbits` (`gameplay.weapons`, provided by `BladeOrbitModule`): each tick call `update(key, owner, copy, BladeOrbits.countOf(copy), center)` and `remove(key)` at the end. `BladeOrbits.key(owner, "turret")` gives one key per carrier (own hit limit). For a hostile mob that carries swords (Rune Bearer): `updateAgainstPlayers(key, mob, weapon, count, damage)`, same orbit, only players are hurt. Needs `BladeOrbitModule` in `dependsOn()`.
- **Never:** Your own orbit displays or hit loop.

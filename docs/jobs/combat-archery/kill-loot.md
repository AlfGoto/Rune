# Smelt and Magnet on weapons

Alfred, 2026-12-23. Both Runes fit every weapon: sword, dagger, trident, axe, bow, crossbow, wand.
This adds to the tool fits of these two Runes in `docs/design-decisions.md` and `docs/jobs/mining.md`.

- **Smelt cooks the raw food** a mob drops (beef, chicken, cod, potato...), with its usual chance.
- **Magnet sends the mob's loot to the killer's inventory**, however far the mob died. What the kill leaves around the mob, within the radius, comes too (like a Rune Cache). What does not fit stays on the ground.
- **The weapon that made the kill decides**, not the item in hand: a Turret, an Allay, an arrow, a Wither wound.

## Small decisions

- **Smelt only touches food.** Smelting the iron sword of a zombie would give a nugget.
- **Smelt rolls once per kill**, for all its food.
- **Spawner mobs count too**: this is loot, not XP.
- **Magnet only pulls the player's own items**, on a broken block and on a kill alike (decided by Alfred, issue #1149). A ground item is marked with its owner (`DropOwner`, `docs/services/drop-owner.md`). Death drops, other players' drops, thrown items and older items (more than 2 ticks old) stay on the ground.
- Not on fishing rods: Magnet has nothing to do there (the catch flies to you).

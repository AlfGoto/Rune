# Cursed: where Cursed Caches are found (#1079)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

## Chests

- Config: `cache-loot` in `config/cursed_sources.yml` (loot table, item, chance).
- Same code as the structure loot (`gameplay.structureloot`), with **no Job Level**.
- "Ancient City chest" = `chests/ancient_city`, not the ice box.
- A chest broken before it was opened (or emptied by a hopper) still rolls its Cursed Cache. There is no gate to check.

## The Wither

- Every Wither drops one Cursed Cache, next to its Nether Star, whatever killed it.
- It despawns like any dropped item.

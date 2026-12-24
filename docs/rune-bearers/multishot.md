# Rune Bearers: Multishot (small decisions)

Design: [`../rune-bearers.md`](../rune-bearers.md). Numbers: `config/multishot_bearer.yml`.

- **Who:** Skeleton, Stray or Bogged with a **bow** in the main hand. A stray is the test mob (no daylight burn).
- **Shots:** 1 normal arrow + Rank extra arrows.
- **Fan:** the round cone of `Multishot.cone` (`docs/services/multishot.md`), not the flat `yawOffset` (only for the Boomerang). The issue said `yawOffset`; the service doc is newer and wins.
- **Damage:** the extra arrows are copies of the normal arrow: same damage.
- **Extra arrows** cannot be picked up and only hurt players: a hit on any other entity is cancelled.

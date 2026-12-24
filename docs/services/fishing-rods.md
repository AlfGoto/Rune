# Craftable fishing rod

- **You need to:** add a craftable fishing rod.
- **Use:** `FishingRods.register(ctx, id, rarity, spec, shape, ingredients)` (`content.items`): the rod, its Blueprint recipe and its Blueprint. The Trait goes in `spec` (effects: `fishing-stats.md`, `extra-catch.md`). See `SwiftRodsModule`.
- **Never:** register the item, the recipe and the Blueprint yourself.

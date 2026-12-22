# What a fishing catch gives

- **You need to:** change what a catch gives (fish, Finds, Blueprints, luck).
- **Use:** `ctx.get(FishingLoot.class)` (`gameplay.fishing`): `add(Kind, reward, weight, rarity)` puts an entry in a kind, `addLuckBonus` for rods, Runes and the Golden Spot. A catch fires `FishingCatchEvent` (the `Drop`, with its Rarity). Needs `FishingLootModule` in `dependsOn()`.
- **Never:** a `PlayerFishEvent` handler that changes the catch, or your own odds.

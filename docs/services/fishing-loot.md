# What a fishing catch gives

- **You need to:** change what a catch gives (fish, Finds, Blueprints, Relics, luck).
- **Use:** `ctx.get(FishingLoot.class)` (`gameplay.fishing`): `add(Kind, reward, weight, rarity)` puts an entry in a kind. A Relic is a `FishedRelic` reward (Job Level gate) in `Kind.RELICS`. Luck: `addLuckBonus` follows the player (rods, Runes), `addSpotLuckBonus` follows the bobber (Golden Spot). A catch fires `FishingCatchEvent` (the `Drop`, with its Rarity). Needs `FishingLootModule` in `dependsOn()`.
- **Never:** a `PlayerFishEvent` handler that changes the catch, or your own odds.

# Blueprints as loot

- **You need to:** give a Blueprint from a loot table, or know the Rarity of a Blueprint.
- **Use:** `BlueprintReward(blueprints, pool)` (`gameplay.blueprints`): one Blueprint of the pool the player has not unlocked. `Blueprints.rarityOf(id)` = the Rarity of the item it unlocks. A new rod needs nothing more than `CraftingRecipe.blueprint(…)` + `Blueprints.register(…)`: it is then fished up.
- **Never:** your own "already unlocked" check in a loot roll, or a hardcoded `Rarity.LEGENDARY` for a Blueprint. (`rarityOf` falls back to it only for an unknown item, e.g. a removed Blueprint that must still be drawn.)

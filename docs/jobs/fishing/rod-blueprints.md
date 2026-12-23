# Rod Blueprints: build decisions

The rules are in `../fishing.md`, "Loot" and "Rods". Numbers: `config/rod_blueprints.yml`. Code: `content.rewards.RodBlueprintLootModule`. Small decisions, can be tuned.

- **1% of the catches** (`fishing.loot.kinds.blueprints`), in every spot family.
- **Rarity first, then one rod of that Rarity**, all equal.

| Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|
| 60 | 27 | 10 | 2.5 | 0.5 |

- A Rarity with no Blueprint left to unlock leaves its share to the other Rarities.
- **Luck** favours better Rarities, like for the other loot (`loot.md`).
- **Unlocked = used.** A Blueprint caught but not used yet can come again.
- A rod is in the pool as soon as its Blueprint is registered.
- **The catch counts as the Rarity of the rod**: loot song and Fishing XP.
- **A Blueprint shows the Rarity of its item**: name colour and Rarity line. The paper and its gold seal are the same for all.

# Fishing Finds: build decisions

The 4 Finds and where they come from: `../fishing.md`, "Finds". Code: `content.finds.FishingFindsModule`. Numbers: `config/fishing_finds.yml`. Small decisions, can be tuned.

- **A catch is the Find source `catch`.** The fishing loot rolls it, not the Find engine.
- A catch is a Find 2 times in 100 (`fishing.loot.kinds.finds`).

| Find | Id | Rarity | Spots | Weight | About 1 catch in |
|---|---|---|---|---|---|
| Black Pearl | `black_pearl` | Rare | Oceans | 0.95 | 52 |
| Glowing Scale | `glowing_scale` | Rare | Caves | 0.95 | 52 |
| Ember Scale | `ember_scale` | Rare | Nether | 0.95 | 52 |
| Golden Hook | `golden_hook` | Legendary | All | 0.05 | 1000 |

- **Luck** brings more Golden Hooks (it favours better Rarities, see `loot.md`).
- The `find_chance` effect does not change these odds: it belongs to the shovel.
- **No bonus XP.** The catch gives its normal XP by Rarity (`../fishing.md`, "Job XP").
- A caught Find has the usual Find sound and particle, at the bobber, on top of the loot song.

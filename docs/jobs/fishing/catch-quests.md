# Catch, Size, Variety, Treasure Quests (#938)

Rule: `../fishing.md`, "Quests". Numbers: `quests.fishing-sizes` in `config/fish_catch_quests.yml`.
Code: `content.quests.FishCatchQuestsModule`. Small decisions, can be tuned.

| Quest | Id | Counts | Common → Legendary |
|---|---|---|---|
| Catch fish | `fish_catch` | Any fish | 10, 15, 20, 30, 50 |
| Catch Rare+ fish | `fish_size` | A fish of Rarity Rare or better (Big, Huge, Giant) | 2, 3, 4, 6, 10 |
| Catch fish types | `fish_variety` | A kind of fish not yet caught for this Quest | 4, then 6 and more, never above the kinds that exist |
| Fish up Runes | `fish_treasure` | A Rune | 2, 3, 4, 6, 10 |

- **A fish** is any item of the fish loot. Junk, useful items and Runes are not fish. A new fish counts by itself.
- **Size base is 2, not 3.** About 1 fish in 8 is Rare or better. With 3, a Legendary Quest was about 165 catches. With 2, about 110.
- The raw Nether fish have no size: they are Common, so they never count for Size.
- **Variety:** the 5 sizes of a fish are one kind.
- **Variety cap: every kind of fish, Nether included.** Lava fishing makes the Nether fish reachable, so every Tier can be finished. With the 4 water kinds only, Uncommon and higher need lava fishing.

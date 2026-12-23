# Lucky rods: build decisions

The line is in `../fishing.md`, "Rods". Numbers: `config/lucky_rods.yml`. Code: `content.items.LuckyRodsModule`. Small decisions, can be tuned.

| Rod | Rarity | Luck | Recipe |
|---|---|---|---|
| `clover_rod` | Common | 20% | 3 lily pads, 1 vanilla fishing rod |
| `charm_rod` | Uncommon | 35% | Clover Rod, 2 gold ingots, 1 emerald, 1 Reinforced Handle |
| `pearl_rod` | Rare | 55% | Charm Rod, 1 Black Pearl, 1 Glowing Scale, 1 Gem Setting |
| `moonlit_rod` | Epic | 80% | Pearl Rod, 2 Black Pearls, 2 Glowing Scales, 2 Abyssal Plates, 1 clock |

Grids (top row first):
- Clover: `LLL / _R_`
- Charm: `GEG / HR_`
- Pearl: `BGS / _R_`
- Moonlit: `BCS / PRP / S_B`

- **Charm Rod has no Find.** Only the Rare and Epic rods need Black Pearls and Glowing Scales.
- It adds up with the Luck of the Sea Rune (`lure-and-luck.md`): Moonlit + Rank 5 = 130%.
- What luck does: `loot.md`. It never changes the share of a kind.
- Slots, Capacity and durability come from the Rarity.

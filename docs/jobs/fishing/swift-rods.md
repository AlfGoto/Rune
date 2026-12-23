# Swift rods: build decisions

The line is in `../fishing.md`, "Rods". Numbers: `config/swift_rods.yml`. Code: `content.items.SwiftRodsModule`. Small decisions, can be tuned.

| Rod | Rarity | Bites faster | Recipe |
|---|---|---|---|
| `reed_rod` | Common | 20% | 3 sugar cane, 1 vanilla fishing rod |
| `minnow_rod` | Uncommon | 30% | Reed Rod, 3 prismarine shards, 1 Reinforced Handle |
| `kingfisher_rod` | Rare | 40% | Minnow Rod, 2 Black Pearls, 1 Gem Setting |
| `stormreel_rod` | Epic | 50% | Kingfisher Rod, 3 Black Pearls, 2 Abyssal Plates, 1 lightning rod |

Grids (top row first):
- Reed: `CCC / _R_`
- Minnow: `PPP / HR_`
- Kingfisher: `BGB / _R_`
- Stormreel: `BLB / PRP / _B_`

- It adds up with the Lure Rune. The floor still applies (`lure-and-luck.md`).
- Slots, Capacity and durability come from the Rarity.

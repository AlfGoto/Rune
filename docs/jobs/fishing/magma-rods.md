# Magma rods: build decisions

The line is in `../fishing.md`, "Rods". Numbers: `config/magma_rods.yml`. Code: `content.items.MagmaRodsModule`. Small decisions, can be tuned.

| Rod | Rarity | Luck in lava | Recipe |
|---|---|---|---|
| `basalt_rod` | Common | +20% | 2 magma blocks, 1 blaze rod, 1 vanilla fishing rod |
| `ember_rod` | Uncommon | +30% | Basalt Rod, 1 magma block, 2 blaze rods, 1 Reinforced Handle |
| `firebrand_rod` | Rare | +40% | Ember Rod, 2 Ember Scales, 1 Gem Setting |
| `inferno_rod` | Epic | +50% | Firebrand Rod, 3 Ember Scales, 2 Abyssal Plates, 1 ghast tear |

Grids (top row first):
- Basalt: `MBM / _R_`
- Ember: `BMB / HR_`
- Firebrand: `SGS / _R_`
- Inferno: `SLS / PRP / _S_`

- The Trait binds `lava_fishing` (`lava-fishing.md`) and `lava_luck`.
- **`lava_luck` only counts for a catch in a Nether spot** (the lava ones). In water the rod has no bonus.
- `fishing_luck` counts everywhere, so the lava bonus is its own effect.
- It adds up with the Luck of the Sea Rune.
- Slots, Capacity and durability come from the Rarity.

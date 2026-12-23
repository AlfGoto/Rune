# Legendary rods: build decisions

The rods are in `../fishing.md`, "Rods". Numbers: `config/legendary_rods.yml`. Code: `content.items.LegendaryRodsModule`. Small decisions, can be tuned.

| Rod | Bites faster | Luck | Extra catch | Lava |
|---|---|---|---|---|
| `tidecaller` Tidecaller | 60% | 100% | 140% | no |
| `worldfisher` Worldfisher | 60% | 100% | 140% | yes, +60% luck there |

- A Legendary keeps the bonuses of the rods it consumes, and each one is a bit stronger than the Epic rod.
- Worldfisher does not consume Tidecaller. It is never weaker than it.
- In lava, Worldfisher has 160% luck (100 + 60).
- French names: Appelle-marée, Pêche-monde.
- Slots, Capacity and durability come from the Rarity.
- The Worldfisher tooltip says "Lava too" without the lava luck number: a Trait text is 2 lines at most.

## Recipes (grids, top row first)

| Rod | Grid | Ingredients |
|---|---|---|
| Tidecaller | `NHN / SLB / ECO` | Stormreel, Moonlit, Maelstrom, Golden Hook, Legendary Core, 2 netherite blocks, 1 beacon, 1 heart of the sea |
| Worldfisher | `NHE / SLB / OCM` | the 4 Epic rods (M = Inferno), Golden Hook, Legendary Core, 1 netherite block, 1 beacon, 1 heart of the sea |

- Upgrade: the Runes of the consumed rods are kept in grid order (Stormreel first), like every Upgrade.
- The Blueprints are fished like the other rod Blueprints (`rod-blueprints.md`), at the Legendary share.

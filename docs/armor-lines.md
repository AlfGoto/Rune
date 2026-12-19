# Armor lines (1.1, D7, D8)

Each line: 4 pieces × 5 Rarities, built with `ArmorLine` (`gameplay.crafting`). Numbers: `config/traits.yml`, key `<line>_<piece>`. No set bonus.
Common pieces are **Starter Recipes**. Every higher piece is an **Upgrade** of the piece below (Runes carry over).

## Bulwark (Tank, unlocked by Mining)

**Built: Common, Uncommon, Rare (12 pieces).** Epic and Legendary come in a later ticket (`ArmorLine.upTo`).
Materials: Mining + Excavation. Worn look and icons: `docs/art-direction.md`.

| Piece | Trait (effect) | Common | Uncommon | Rare |
|---|---|---|---|---|
| Helmet | Projectile Protection (`projectile_protection`, %) | 4 | 8 | 12 |
| Chestplate | Protection (`protection`, %) | 4 | 8 | 12 |
| Leggings | Thorns (`thorns`, level) | 1 | 2 | 3 |
| Boots | Knockback resistance (`bulwark_knockback`, %) | 10 | 20 | 30 |

- Protection and Thorns are the same effects as the Protection and Thorns Runes: they **stack** with them (Protection capped at 80%, D46 for Thorns).
- Knockback resistance is an `AttributeLayers` layer, checked 4 times a second.
- Thorns hits show a small spark burst (`EffectUsedEvent` preset `thorns`).

| Rarity | Recipe (materials) | Unlock |
|---|---|---|
| Common | Cobblestone, vanilla armor shape | Starter Recipe (Mining 1) |
| Uncommon | Brick + the Common piece | Mining 5 |
| Rare | Iron Ingot + the Uncommon piece | Mining 10 |

Names: Bulwark / Reinforced Bulwark / Tempered Bulwark + piece (FR: du Rempart / renforcé / trempé).

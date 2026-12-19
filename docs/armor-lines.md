# Armor lines (1.1, D7, D8)

Built with `ArmorLine` (`gameplay.crafting`). One section per line. Numbers: `config/traits.yml`, key `<line>_<piece>.<rarity>`.
Ids: `<line>_<rarity>_<piece>`. Each piece is an Upgrade of the one below (Runes carry over). No set bonus.

## Verdant (survival, Excavation) — Common to Rare built

**Unlocked by Excavation.** Common = Starter Recipes (level 1). Uncommon = level 5, Rare = level 11 (like Excavation tools of the same Rarity).
**Materials: Farming + Excavation only.** Epic and Legendary come in their own ticket (`ArmorLine.upTo`).

| Piece | Trait | Common | Uncommon | Rare |
|---|---|---|---|---|
| Helmet | **Eating heals** HP (`verdant_food_heal`) | 1 | 2 | 3 |
| Chestplate | **Regeneration**: HP every 10 s, any hunger (`verdant_regen`) | 1 | 2 | 3 |
| Leggings | **Less hunger**: % chance a hunger loss is cancelled (`verdant_hunger_save`) | 10 | 20 | 30 |
| Boots | **Eating saturates**: extra saturation (`verdant_food_saturation`) | 1 | 2 | 3 |

HP: 1 = half a heart.

| Rarity | Recipe (Common: vanilla armor shape; others: Upgrade of the piece below) | Level |
|---|---|---|
| Common | Wheat (Farming) | 1 (Starter) |
| Uncommon | Clay ball (Excavation) + previous piece | 5 |
| Rare | Hay bale (Farming) + previous piece | 11 |

Upgrade grids: helmet `MMM`/`MPM`, chestplate `MPM`/`MMM`/`MMM`, leggings `MMM`/`MPM`/`M M`, boots `MPM`/`M M` (`M` = material, `P` = previous piece).

- Looks: presets `verdant_regen` (a heart), `verdant_food_heal` (green sparkles + burp), `verdant_hunger_save` (compost) in `EffectPresets`.
- Eating: the bonus is applied one tick after the food, so it is on top of it.
- Textures: `art-direction.md` ("Armor lines").
- Trait value read with `ActiveEffects.total` (one piece gives each effect). Broken pieces give nothing (D44).

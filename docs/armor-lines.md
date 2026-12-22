# Armor lines (1.1, D7, D8)

Rules of every line: `docs/history/rework-1.1.md` D7, D8. Built with `ArmorLine` (see `docs/architecture.md`).
Numbers live in `config/<line>.yml` or `config/traits.yml` (`traits.<line>_<piece>.<rarity>`). All numbers are small decisions.
Common pieces are **Starter Recipes**. Every higher piece is an **Upgrade** of the piece below (Runes carry over). No set bonus.

## Gale (Movement)

- **Unlocked by Farming.** Common = Starter Recipes. Uncommon = Farming Level 4. Rare = Farming Level 11 (same as the hoes of that Rarity).
- **Built: all 5 Rarities (20 pieces).** Epic = Farming Level 17, Legendary = Farming Level 23 (no Blueprint).
- Each piece is an Upgrade of the one below: Runes carry over.
- Materials (Farming + Woodcutting): Common = Wheat, Uncommon = Block of Bamboo, Rare = Cherry Log, Epic = Pale Oak Log, Legendary = Melon.
- **Rare materials (D9, `ArmorLine.rareMaterials`)**: one cell of the grid each, one item per piece.
  Epic = 1 **Golden Sapling**. Legendary = 1 **Golden Log** + 1 **Golden Wheat Seeds** (both replace a material cell, counted from the last cell).
- Upgrade grid: the vanilla armor shape with the old piece in place of one material. Tunic and Shoes: old piece in the middle of the top row. Hood and Trousers: old piece in the middle of the second row.
- Gale uses its worn textures (`.equipment`) at every Rarity, so Common to Rare changed look too (like Bulwark).
- Unlock Levels are in `config/gale.yml` (`gale.unlock-level.<rarity>`).
- Effects use `ActiveEffects` and `AttributeLayers` (walk speed, jump strength); fall damage is cut in a listener.
- The Gale walk speed also makes gliding faster, by the same % (`jobs/agility.md`, "Faster gliding").

| Piece | Rarity | Trait | Numbers | Recipe |
|---|---|---|---|---|
| Gale Hood (helmet) | Common to Legendary | Walk faster | 2% / 4% / 6% / 8% / 10% | 5 Wheat / Upgrade + 5 Bamboo Block / Upgrade + 5 Cherry Log / Upgrade + 4 Pale Oak Log + Golden Sapling / Upgrade + 3 Melon + Golden Log + Golden Wheat Seeds |
| Gale Tunic (chestplate) | Common to Legendary | Less fall damage | 25% / 60% / **100% (none)** / 100% / 100% (already none at Rare) | 8 Wheat / Upgrade + 8 Bamboo Block / Upgrade + 8 Cherry Log / Upgrade + 7 Pale Oak Log + Golden Sapling / Upgrade + 6 Melon + Golden Log + Golden Wheat Seeds |
| Gale Trousers (leggings) | Common to Legendary | Walk faster | 4% / 8% / 12% / 16% / 20% | 7 Wheat / Upgrade + 7 Bamboo Block / Upgrade + 7 Cherry Log / Upgrade + 6 Pale Oak Log + Golden Sapling / Upgrade + 5 Melon + Golden Log + Golden Wheat Seeds |
| Gale Shoes (boots) | Common to Legendary | Jump higher | 10% / 20% / 35% / 50% / 70% | 4 Wheat / Upgrade + 4 Bamboo Block / Upgrade + 4 Cherry Log / Upgrade + 3 Pale Oak Log + Golden Sapling / Upgrade + 2 Melon + Golden Log + Golden Wheat Seeds |

Ids: `gale_<rarity>_<piece>` (e.g. `gale_rare_boots`). Epic names: "Gale Gilded …"; Legendary: "Gale Golden …" (FR: dorée / en or). The chestplate is already at 100% at Rare, so it does not grow.

## Bulwark (Tank, unlocked by Mining)

**Built: all 5 Rarities (20 pieces).**
Materials: Mining + Excavation. Worn look and icons: `docs/art-direction.md`.

| Piece | Trait (effect) | Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|---|---|
| Helmet | Projectile Protection (`projectile_protection`, %) | 4 | 8 | 12 | 16 | 20 |
| Chestplate | Protection (`protection`, %) | 4 | 8 | 12 | 16 | 20 |
| Leggings | Thorns (`thorns`, level) | 1 | 2 | 3 | 4 | 5 |
| Boots | Knockback resistance (`bulwark_knockback`, %) | 10 | 20 | 30 | 40 | 50 |

- Protection and Thorns are the same effects as the Protection and Thorns Runes: they **stack** with them (Protection capped at 80%, D46 for Thorns).
- Knockback resistance is an `AttributeLayers` layer, checked 4 times a second.
- Thorns hits show a small spark burst (`EffectUsedEvent` preset `thorns`).

| Rarity | Recipe (materials) | Unlock |
|---|---|---|
| Common | Cobblestone, vanilla armor shape | Starter Recipe (Mining 1) |
| Uncommon | Brick + the Common piece | Mining 5 |
| Rare | Iron Ingot + the Uncommon piece | Mining 10 |
| Epic | **Tungsten Ingot** (Mining, D9) + the Rare piece | Mining 18 |
| Legendary | **Crystallized Soul** (Excavation Find, Epic) + the Epic piece | Mining 22 |

Upgrade grids are the shared `ArmorLine` ones. Legendary needs no Blueprint. Levels match Obsidian (18) and Briseroc (22).

Names: Bulwark / Reinforced / Tempered / Tungsten / Titan Bulwark + piece (FR: du Rempart / renforcé / trempé / de tungstène / titanesque).

## Verdant (survival, Excavation) — built (Common to Legendary, 20 pieces)

**Unlocked by Excavation.** Common = Starter Recipes (level 1). Uncommon = level 5, Rare = level 11, Epic = 17, Legendary = 23 (Epic/Legendary levels are decided, tunable). Levels are in `config/verdant.yml` (`verdant.unlock-level.<rarity>`).
**Materials: Farming + Excavation only.** Legendary pieces need no Blueprint.

| Piece | Trait | Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|---|---|
| Helmet | **Eating heals** HP (`verdant_food_heal`) | 1 | 2 | 3 | 4 | 6 |
| Chestplate | **Regeneration**: HP every 10 s, any hunger (`verdant_regen`) | 1 | 2 | 3 | 4 | 6 |
| Leggings | **Less hunger**: % chance a hunger loss is cancelled (`verdant_hunger_save`) | 10 | 20 | 30 | 45 | 65 |
| Boots | **Eating saturates**: extra saturation (`verdant_food_saturation`) | 1 | 2 | 3 | 4 | 6 |

HP: 1 = half a heart.

| Rarity | Recipe (Common: vanilla armor shape; others: Upgrade of the piece below) | Level |
|---|---|---|
| Common | Wheat (Farming) | 1 (Starter) |
| Uncommon | Clay ball (Excavation) + previous piece | 5 |
| Rare | Hay bale (Farming) + previous piece | 11 |
| Epic | **Golden Wheat Seeds** (Farming Find) + previous piece | 17 |
| Legendary | **Crystallized Soul** (Excavation Find) + previous piece | 23 |

Upgrade grids: helmet `MMM`/`MPM`, chestplate `MPM`/`MMM`/`MMM`, leggings `MMM`/`MPM`/`M M`, boots `MPM`/`M M` (`M` = material, `P` = previous piece).

- Looks: presets `verdant_regen` (a heart), `verdant_food_heal` (green sparkles + burp), `verdant_hunger_save` (compost) in `EffectPresets`.
- Eating: the bonus is applied one tick after the food, so it is on top of it.
- Textures: `art-direction.md` ("Armor lines").
- Trait value read with `ActiveEffects.total` (one piece gives each effect). Broken pieces give nothing (D44).

## Storm (Damage, unlocked by Woodcutting)

**Built: all 5 Rarities (20 pieces).**
Code: `content.items.StormArmorLineModule` + `StormListener`.

Effects (melee hits by the wearer only):
- **Might**: % more melee damage. Chestplate and leggings add up.
- **Strike**: % chance of lightning on the target. Each piece (helmet, boots) rolls its own chance.
  One strike = 4 HP (`traits.storm.lightning_damage`), lightning damage, no real bolt (no fire).
  Visual: `EffectUsedEvent` + preset `storm_strike`.

| Piece | Rarity | Trait | Numbers | Recipe |
|---|---|---|---|---|
| Helmet | Common to Legendary | Strike | 4% / 7% / 10% / 14% / 20% | shape of vanilla armor |
| Chestplate | Common to Legendary | Might | +6% / +10% / +15% / +22% / +32% | same |
| Leggings | Common to Legendary | Might | +4% / +7% / +11% / +16% / +24% | same |
| Boots | Common to Legendary | Strike | 3% / 5% / 8% / 11% / 16% | same |

Recipes (Job = Woodcutting):

| Rarity | Unlock | Materials (Mining + Woodcutting) | Made from |
|---|---|---|---|
| Common | Starter Recipe (Woodcutting 1) | Copper ingot (Mining) | the materials only |
| Uncommon | Woodcutting 4 (like the Copper Axe) | Dark oak log (Woodcutting) | the Common piece |
| Rare | Woodcutting 11 (like the Breeze Axe) | Diamond (Mining) | the Uncommon piece |
| Epic | Woodcutting 18 | **Tungsten ingot** (Mining, rare) | the Rare piece |
| Legendary | Woodcutting 25 (no Blueprint) | **Golden Log** (Woodcutting, rare) | the Epic piece |

Epic and Legendary use the rare materials (D9): same Upgrade grid as the Rare recipe (8 / 5 / 7 / 4 cells of material for chestplate / helmet / leggings / boots). A Legendary chestplate needs 8 Golden Logs (about 1/1000 per tree): it is **broken on purpose** at the top (D7).

Names: "Common Storm Helmet" / "Casque de tempête commun" (and so on). Protection follows `armor.*` by Rarity.

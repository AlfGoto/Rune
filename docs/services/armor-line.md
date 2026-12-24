# Armor line

- **You need to:** add an armor line (4 pieces x 5 Rarities).
- **Use:** `ArmorLine.named(line, job)` (`gameplay.crafting`): ids, Trait per piece (values in `traits.<line>_<piece>.<rarity>`), materials, levels. Builds the 20 pieces and 20 recipes (16 Upgrades, Runes carry over). `.rareMaterials(Rarity, …)` swaps 1 to 3 material cells for rare Finds (Golden Sapling, Golden Log, golden seeds), `.equipment(…)` sets the worn look. Register it in its own module (see `TestArmorLineModule`, `GaleLineModule`, `BulwarkModule`, `StormArmorLineModule`, `VerdantArmorModule`; lines: `docs/armor-lines.md`).
- **Never:** 80 hand-written pieces and recipes.

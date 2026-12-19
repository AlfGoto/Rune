# Armor lines (1.1)

Rules of every line: `docs/rework-1.1.md` D7, D8. Built with `ArmorLine` (see `docs/architecture.md`).
Numbers live in `config/<line>.yml` (`traits.<line>_<piece>.<rarity>`). All numbers are small decisions.

## Gale (Movement)

- **Unlocked by Farming.** Common = Starter Recipes. Uncommon = Farming Level 4. Rare = Farming Level 11 (same as the hoes of that Rarity).
- **Built so far: Common, Uncommon, Rare (12 pieces).** Epic and Legendary come in their own ticket.
- Each piece is an Upgrade of the one below: Runes carry over.
- Materials (Farming + Woodcutting): Common = Wheat, Uncommon = Block of Bamboo, Rare = Cherry Log.
- Upgrade grid: the vanilla armor shape with the old piece in place of one material. Tunic and Shoes: old piece in the middle of the top row. Hood and Trousers: old piece in the middle of the second row.
- Unlock Levels are in `config/gale.yml` (`gale.unlock-level.<rarity>`).
- Effects use `ActiveEffects` and `AttributeLayers` (walk speed, jump strength); fall damage is cut in a listener.

| Piece | Rarity | Trait | Numbers | Recipe |
|---|---|---|---|---|
| Gale Hood (helmet) | Common / Uncommon / Rare | Walk faster | 2% / 4% / 6% | 5 Wheat / Upgrade + 5 Bamboo Block / Upgrade + 5 Cherry Log |
| Gale Tunic (chestplate) | Common / Uncommon / Rare | Less fall damage | 25% / 60% / **100% (none)** | 8 Wheat / Upgrade + 8 Bamboo Block / Upgrade + 8 Cherry Log |
| Gale Trousers (leggings) | Common / Uncommon / Rare | Walk faster | 4% / 8% / 12% | 7 Wheat / Upgrade + 7 Bamboo Block / Upgrade + 7 Cherry Log |
| Gale Shoes (boots) | Common / Uncommon / Rare | Jump higher | 10% / 20% / 35% | 4 Wheat / Upgrade + 4 Bamboo Block / Upgrade + 4 Cherry Log |

Ids: `gale_<rarity>_<piece>` (e.g. `gale_rare_boots`).

# Fishing loot: how the roll works (#919)

Odds and rules: `../fishing.md`, "Loot".
Code: `gameplay.fishing.FishingLoot` (the roll), `content.rewards.FishingLootContentModule` (the items).

1. The **kind** is rolled: the odds in "Loot" (`fishing.loot.kinds` in `config/fishing.yml`). A kind with nothing to give (Finds, Blueprints until they have entries) leaves its share to the others: fish 72%, useful 13%, Runes 10%, junk 4%.
2. **One entry of that kind** is rolled. Luck only acts here.

An entry says which **spot families** it comes from (a fish must). A catch only rolls the entries of its spot's family.

- **Luck:** an entry weighs `base weight × (1 + luck) ^ (its Rarity index)`, Common = 0 … Legendary = 4. So +50% luck multiplies a Legendary weight by 5, and never changes the share of a kind. Sources add up (`FishingLoot.addLuckBonus`).
- Every result has a Rarity. A catch fires `FishingCatchEvent` (the result and where the bobber was).
- The result is the item that flies out of the water. Vanilla XP orbs stay.

Entries (small decisions; fish use the vanilla odds, then a size: `fish-sizes.md`):

| Kind | Entry (Rarity, base weight) |
|---|---|
| Fish, oceans and caves | Cod (60), Salmon (25), Pufferfish (13), Tropical Fish (2). The size gives the Rarity |
| Fish, Nether | Magma Fish (C, 60), Ghostray (C, 25), Bone Pike (C, 15). No size |
| Useful | 2-5 Prismarine Shards (C, 22), 2-4 Amethyst Shards (C, 18), Nautilus Shell (U, 16), Name Tag (U, 14), 1-3 Gold Ingots (U, 12), Saddle (U, 10), 1-2 Diamonds (R, 6), Repair Kit (R, 4) |
| Junk | Old Boot `old_boot` (C, 30), 1-3 Sticks (C, 25), 1-2 Bones (C, 20), 1-2 String (C, 20), Bowl (C, 5) |

**Rune Rarity** (`fishing.loot.rune-odds`), then one Rune of that Rarity, all equal. If there is none, one Rarity lower.

| Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|
| 70% | 22% | 6.5% | 1.3% | 0.2% |

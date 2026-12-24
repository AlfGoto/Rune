# Cursed tier

- **You need to:** list Rarities, or add a Cursed Rune.
- **Use:** `Rarity.normal()` (`text`) = the five Rarities; `rarity.isCursed()`. A Cursed Rune = `RuneSpec….rarity(Rarity.CURSED)`: it goes into the Cursed Cache by itself (`RuneRegistry.cursed()`), is left out of `obtainable()` and costs 2 Capacity.
- **Never:** `Rarity.values()` (it holds Cursed; a test fails), or a Cursed entry in another loot table.

# Faster bites and fishing luck of a rod

- **You need to:** give a rod or a Rune faster bites or better fishing luck.
- **Use:** bind the effect `bite_speed` or `fishing_luck` (`FishingStatsModule`, `gameplay.fishing`), in %. Trait and Runes add up, the floor is applied for you. Luck for lava catches only (Magma rods): `lava_luck`. A bonus that is not on the rod: `FishingLoot.addLuckBonus`.
- **Never:** change the wait yourself, or add a vanilla Lure / Luck of the Sea enchantment. Bind the effect.

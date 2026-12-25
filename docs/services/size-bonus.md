# Size bonus

- **You need to:** make a Rune change the player's size, like Growth and Shrink do.
- **Use:** `AttributeRunes.addScaleBonus(player -> 0.25)` (`gameplay.playerrunes`; 0.25 = +25%). Add it once, in `enable`. Needs `PlayerRunesModule` in `dependsOn()`. Your bonus joins the Growth minus Shrink sum, then the same limits apply (-90% to +1500%). User: Colossus (`docs/cursed-runes/colossus.md`).
- **Never:** set `Attribute.SCALE` yourself. It would be overwritten, and it would skip the limits.

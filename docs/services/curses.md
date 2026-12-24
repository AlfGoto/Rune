# Curses and live values

- **You need to:** give a curse malus in % on Attack Speed or mining speed, or a Rune value that changes with what the player does (still, moving).
- **Use:** a malus is a `Stacking.Source(AttackSpeed.CURSE, 25)` or `(SpeedBonuses.CURSE, 25)`: applied last, it multiplies (`Stacking.curseFactor`). `ActiveEffects.addLive((player, item, installed) -> …)` adds sources to an item from the player's state; after it flips, call `SpeedBonuses.refresh(player)`. `AttackSpeed.multiplier(sources)` / `percent(sources)` for a clock of your own.
- **Never:** a negative `attack_speed` source for a curse (it adds up, so other Runes cancel it), your own attack or mining speed attribute.
- **Limit:** live sources are not on the item's "When in Main Hand" tooltip (the player gets them as an attribute).

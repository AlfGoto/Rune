# Click price

- **You need to:** make an Active Rune click cost something (hearts...) instead of a cooldown.
- **Use:** implement `ClickPrice` (`gameplay.runes`) and register it with `Activations.priceWith`. `replacesCooldown` = skip the cooldown check and start, `mayClick` = may it fire, `charge` = pay once per click, only if a Rune really fired (an echo is free). The gap between two clicks goes through `CooldownService`. Example: `BloodPrice`.
- **Never:** your own cooldown map, or a check in each Rune.

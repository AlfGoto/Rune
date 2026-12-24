# Add a Rune

- **You need to:** add a Rune (passive or Active).
- **Use:** `RuneSpec.configured(ctx, id).rarity(…).fits(…).register()` (`gameplay.runes`). Active Runes add `.active(effectSupplier)` (and `.cooldown(…)` if needed). An Active Rune with its **own button** (Agility Runes) uses `.ownButton()` instead and listens to the key reader. Numbers in `config/runes.yml`.
- **Never:** `new Rune(…)`, an empty Effect as a name.

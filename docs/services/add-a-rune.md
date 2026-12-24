# Add a Rune

- **You need to:** add a Rune (passive or Active).
- **Use:** `RuneSpec.configured(ctx, id).rarity(…).fits(…).register()` (`gameplay.runes`). Active Runes add `.active(effectSupplier)` (and `.cooldown(…)` if needed). An Active Rune with its **own button** (Agility Runes) uses `.ownButton()` instead and listens to the key reader. Echo fires Active Runes again: a Rune with its own trigger calls `Echoes.fired` (`docs/services/echoes.md`); add `.noEcho()` if a second click turns the Rune off, or `.runningWhile(…)` if it lasts (`docs/player-runes/echo.md`). Numbers in `config/runes.yml`.
- **Never:** `new Rune(…)`, an empty Effect as a name.

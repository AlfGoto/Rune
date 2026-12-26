# Add a Rune

- **You need to:** add a Rune (passive or Active).
- **Use:** `RuneSpec.configured(ctx, id).rarity(…).fits(…).register()` (`gameplay.runes`). Active Runes add `.active(effectSupplier)` (and `.cooldown(…)` if needed). An Active Rune with its **own button** (Agility Runes) uses `.ownButton()` instead and listens to the key reader. Cooldown, Echo and action bar message come from `Activations` (`docs/services/activations.md`): a Rune with its own trigger builds an `Activation` and calls `activations.use(player, activation)`, never `CooldownService` or `Echoes`. If it lasts, set `.cooldown(0)`, add `.runningWhile(…)` (a second click that turns it off gets no echo), and call `activations.ended(player, id, recharge)` at every real end (`docs/player-runes/echo.md`). Numbers in `config/runes.yml`.
- **Never:** `new Rune(…)`, an empty Effect as a name.

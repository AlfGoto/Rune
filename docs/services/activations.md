# Activations

- **You need to:** make an active effect fire from a player input (right-click, double-tap, Space, sneak, landing), with its cooldown, its Echo and its action bar message.
- **Use:** `Activations` (`gameplay.runes`, `ctx.get(Activations.class)`). One input = one call: `use(player, input, uses)`. `uses` = **every** `Activation` the input triggers.
- **One `Activation`:** `key` (Rune id or `trait:<id>`), `name` (action bar), `cooldownSeconds` (0 = no cooldown), `run()` (true when it really did something), `again()` (the echo, if not the same as `run()`), `stillRunning()` (for an effect that lasts).
- **Optional:** `withFloor(s)`: the cooldown never goes below `s`, Recharge included (Dash: 4 s). `asQuiet()`: no "X used. Cooldown" message; "X is recharging" stays (Dash).
- **Order, always:** 1. may it fire (a recharging use is skipped, the others fire) → 2. fire → 3. pay (start the cooldown of each use that fired, once per input) → 4. Echo (each use that fired and was not just turned off) → 5. one action bar message.
- **Right-click:** `RuneClickEvent` has one listener (`Activations.onClick`). Register a source with `addClickSource`. The tool's Active Runes (`ActiveRunes`) are the first one.
- **Broken tools** give no uses. A second click on a running effect turns it off: no echo.
- **Never:** call `CooldownService` or `Echoes` yourself for an active effect. Go through `use`.
- See also: `cooldowns.md`, `echoes.md`, `click-use.md`.

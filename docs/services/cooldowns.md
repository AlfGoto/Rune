# Cooldowns

- **You need to:** start, read or refuse on a cooldown; the "ready again" cue.
- **Use:** `CooldownService.start(player, key, seconds)` / `remaining` / `blocked`. Key = Rune id or `trait:<id>`. Recharge is applied for you (`start(…, seconds, floorSeconds)` = never below the floor). Cooldown from the **end** of an effect: `startAfter(player, key, effectSeconds, cooldownSeconds)` at the start, then `start` at the real end (Worm Form). A "ready again" cue: listen to `CooldownReadyEvent` (fired once per ended cooldown by `sweep(player)`, from `Heartbeat`), never poll `remaining`.
- **Active effects** (right-click, double-tap...): do not call `start` / `remaining` yourself. Go through `activations.md`: it checks and starts the cooldown.
- **Never:** a `Map<UUID, Long>`.

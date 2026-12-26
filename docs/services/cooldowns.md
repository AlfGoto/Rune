# Cooldowns

- **You need to:** start, read or refuse on a cooldown; the "ready again" cue.
- **Use:** `CooldownService.start(player, key, seconds)` / `remaining` / `blocked`. Key = Rune id or `trait:<id>`. Recharge is applied for you (`start(…, seconds, floorSeconds)` = never below the floor). An **active effect** never calls it: go through `Activations` (`use`, and `ended` for an effect that lasts: `activations.md`). Only shots, attacks and Allay Runes call it. A "ready again" cue: listen to `CooldownReadyEvent` (fired once per ended cooldown by `sweep(player)`, from `Heartbeat`), never poll `remaining`.
- **Active effects** (right-click, double-tap...): do not call `start` / `remaining` yourself. Go through `activations.md`: it checks and starts the cooldown.
- **Never:** a `Map<UUID, Long>`.

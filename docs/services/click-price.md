# Click price

- **You need to:** make active effects cost something (hearts...) instead of a cooldown.
- **Use:** implement `ClickPrice` (`gameplay.runes`) and register it with `Activations.priceWith`. `replacesCooldown` = skip the cooldown check and start of every effect that has a cooldown (tool Runes, Dash, Relics), `mayClick` = may a paid effect fire, `charge` = pay once per input, only if a paid effect really started (an echo, a turn-off or a free effect pays nothing). The gap between two inputs goes through `CooldownService` (allowed in `ActivationGuardTest`). Example: `BloodPrice`.
- **Has a cooldown:** `Activation.hasCooldown()` = `cooldownSeconds > 0`, or `withCooldownAtEnd()` (Turret, Flying Sword, Worm Form: their cooldown starts at `activations.ended`). A Rune marks it with `RuneSpec.cooldownAtEnd()`.
- **Never:** your own cooldown map, or a check in each Rune.

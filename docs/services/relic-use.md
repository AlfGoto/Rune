# Relic use

- **You need to:** make a Relic Trait fire on a right-click (a Relic like Harvest Moon, Fang Line, Fang Wave, Sandworm, Rift, Worldheart).
- **Use:** `RelicUse.of(items, tool, cooldownKey, cooldownSeconds, run, again)` (`gameplay.runes`). It builds the `Activation` of the Relic. Your class implements `Activations.ClickSource` and is registered with `ctx.get(Activations.class).addClickSource(...)`.
- **Never:** listen to `RuneClickEvent` yourself, or call `CooldownService` / `Echoes`. `Activations` does the cooldown, the Echo and the message.
- **`run`** is the click: true only when it really did something. Send the "nothing to do" message here, only when the Relic has one (Harvest Moon, Worldheart). Sandworm and Fang Line stay silent. A false `run` starts no cooldown.
- **`again`** is the Echo: no message here.
- **Name on the action bar:** the name of the item used. A Relic shows "X used. Cooldown: Ns" like a tool Rune.
- **One input:** a click that fires a Relic and an Active Rune is one call to `Activations.use`, so one action bar message.
- A Relic that needs "the click must not path or strip a block" still uses `Triggers.addClickUse`.
- See also: `activations.md`.

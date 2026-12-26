# Echoes

- **You need to:** make a new active effect (Active Rune, Trait right-click, or a new trigger: own key, double tap, landing…) fire a second time for a player with the Echo Rune.
- **Use:** `Echoes` (`gameplay.runes`, `ctx.get(Echoes.class)`, depend on `EchoesModule`). Right after your effect **really fired**, call `echoes.fired(player, again)`. `again` returns true if it did something. Pass `stillRunning` first (`fired(player, stillRunning, again)`) if it lasts: the 0.5 s counts from the moment it is false.
- **`again` is your own action, without** the check, the cooldown start and the `Echoes` call. Split your listener in two: "check + cooldown", then "do it". The first use and the echo both call "do it". So the echo is free and never echoes itself. Check in `again` that the player still has the effect (held item).
- **An echo that cannot run** (wrong state, nothing to aim at): return false. It is lost, no message.
- **Everything that goes through `Activations`** (`activations.md`, including right-click Active Runes) already calls it for you. Say `runningWhile(…)` in `RuneSpec` if the Rune lasts. A click on a Rune that still runs (a second click turns it off) gets no echo.
- **Never:** your own timer or `Map` for a second use. Passive Runes, normal attacks and shots do not echo.

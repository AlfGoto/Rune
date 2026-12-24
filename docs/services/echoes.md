# Echoes

- **You need to:** make a new Active Rune (or a new trigger of one: own key, double tap, landing…) fire a second time for a player with the Echo Rune.
- **Use:** `Echoes` (`gameplay.runes`, `ctx.get(Echoes.class)`, depend on `EchoModule`). Right after your Rune **really fired**, call `echoes.fired(player, again)`. `again` returns true if it did something. Pass `stillRunning` first (`fired(player, stillRunning, again)`) if the Rune lasts: the 0.5 s counts from the moment it is false.
- **`again` is your own action, without** the check, the cooldown start and the `Echoes` call. Split your listener in two: "check + cooldown", then "do it". The first use and the echo both call "do it". So the echo is free and never echoes itself.
- **An echo that cannot run** (wrong state, nothing to aim at): return false. It is lost, no message.
- **Right-click Active Runes** (`ActiveRunes`) already call it for you. Say `noEcho()` in `RuneSpec` if a second use turns the Rune off, `runningWhile(…)` if it lasts.
- **Never:** your own timer or `Map` for a second use. Passive Runes and Trait clicks do not echo.

# Note suite

- **You need to:** play a small melody (several notes over time) in an effect look.
- **Use:** `NoteSuite` (`visuals.feedback`): `new NoteSuite(List.of(new NoteSuite.Note(tick, sound, click, volume), …)).play(player)`. `click` = note block clicks (0 to 24). The notes follow the player; players near hear it. Call it from an `EffectLook`.
- **Never:** your own `runTaskLater` chain of `playSound`.

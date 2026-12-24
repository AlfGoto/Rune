# Rune Bearers

- **You need to:** let a mob carry a Rune and use it against players, or know if a mob is a Rune Bearer.
- **Use:** `ctx.get(RuneBearers.class).add(ability)` (`gameplay.bearers`) from your own module, which depends on `RuneBearersModule`. A `BearerAbility` says which Rune, which mobs, how often and what it does. `RuneBearers.isBearer / runeOf / rankOf(entity)` read a mob. Example: `content/bearers/ZapBearer`.
- **Never:** your own spawn pick, floating Rune, task per mob, or an effect that hurts anything but players.

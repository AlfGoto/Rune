# Loadout guard

- **You need to:** refuse removing a Rune.
- **Use:** `LoadoutGuard`, registered with `ctx.get(LoadoutGuards.class).register(…)`.
- **Never:** a check inside a menu.
- A guard that saves data on the item moves it in `carry` (an Upgrade). `check` must change nothing.

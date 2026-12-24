# Loadout guard

- **You need to:** refuse removing a Rune.
- **Use:** `LoadoutGuard`, registered with `ctx.get(LoadoutGuards.class).register(…)`.
- **Never:** a check inside a menu.

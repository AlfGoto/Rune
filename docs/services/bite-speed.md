# Faster bites where the bobber is

- **You need to:** make fish come faster in a place (the Golden Spot), for every line there, with any rod.
- **Use:** `ctx.get(BiteSpeed.class).add(bobber -> speed)` (`gameplay.fishing`): `2` = twice as fast, `1` = no change. It runs the hook's countdowns faster each tick, so it multiplies with rods and Runes and also works on a line already out. The catch window never changes. Lava bobbers (timed by the plugin) read the same speed. Needs `BiteSpeedModule` in `dependsOn()`.
- **Never:** `setMinWaitTime` / `setMaxWaitTime` for a place bonus (the place is not known at the cast), or your own hook loop.

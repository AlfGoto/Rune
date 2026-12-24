# Swallow

- **You need to:** take a mob out of the world for a while (under the ground), or know if it is there.
- **Use:** `Swallows.open(player, groundPoint, radius, underTicks)` / `release(entity)` / `Swallows.isSwallowed(entity)` (`gameplay.quicksand`). A swallowed mob is already `IgnoredMobs`: pickers need nothing more.
- **Never:** `setAI(false)` on a real mob without saving how to undo it on the mob.

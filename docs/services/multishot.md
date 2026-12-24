# Extra projectiles

- **You need to:** shoot extra projectiles (Multishot).
- **Use:** `Multishot.extra(sources)` (`gameplay.weapons`) = how many extra shots; `Multishot.yawOffset(index, step)` = their flat fan; `Multishot.cone(aim, index, step, max)` = a round cone (the wand's beams). Bow shots are done by `MultishotListener` (copies the arrow with `Entity.copy`, so damage and effects carry). Turret, Arrow Rain and Laser call `extra` and `yawOffset`.
- **Never:** Your own Multishot count or spread.

# Extra projectiles

- **You need to:** shoot extra projectiles (Multishot).
- **Use:** `Multishot.extra(sources)` (`gameplay.weapons`) = how many extra shots; `Multishot.yawOffset(index, step)` = their fan. Bow shots are done by `MultishotListener` (copies the arrow with `Entity.copy`, so damage and effects carry). Turret, Arrow Rain and Laser call the same two methods.
- **Never:** Your own Multishot count or spread.

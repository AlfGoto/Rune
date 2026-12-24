# Extra projectiles

- **You need to:** shoot extra projectiles (Multishot).
- **Use:** `Multishot.extra(sources)` (`gameplay.weapons`) = how many extra shots; `Multishot.cone(aim, count, degrees, turn)` = their directions in a round cone, with `Multishot.coneDegrees` (width) and `Multishot.randomTurn()`. `Multishot.randomCone(aim, count, halfDegrees, random)` = directions all spread at random in a cone (Shotgun). Beams from a player: `LaserShot.fireCone`. Bow shots are done by `MultishotListener` (copies the arrow with `Entity.copy`, so damage and effects carry). `Multishot.yawOffset` (flat fan) is only for the Boomerang.
- **Never:** Your own Multishot count or spread.

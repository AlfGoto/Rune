# Area ring

- **You need to:** show the reach of something placed on the ground.
- **Use:** `AreaRing.draw(center, radius, count, rotation, color)` (`gameplay.weapons`): a light ring of dust on the ground. Call it from one `Heartbeat` beat, never a task per ring.
- **Never:** Your own particle loop or a task per turret.

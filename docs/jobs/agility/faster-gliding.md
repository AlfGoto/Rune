# Faster gliding (Alfred, 2026-12-22, #1004)

- **A faster player also glides faster: +25% speed = 25% faster gliding** than the same flight without the bonus.
- **Every speed bonus counts together:** Swiftness, the Gale Hood and Trousers, a vanilla Speed potion, and any future source (it reads the movement speed attribute, not a list).
- **Sprinting and slowdowns do not count.** Gliding is never slower than vanilla.
- **Rockets and the gliding Dash get the same %.**
- Any wings count (vanilla elytra, Elytra Rune, later Icarus). No design cap.

## Small decisions

- **Gliding:** no velocity is sent. The player's gravity is raised by the same % while they glide. The player's own game computes the flight, so it is smooth.
  - Same flight path, only faster: you go as far for the same height, and lose height faster per second.
  - No snowball: long level flight settles at a stable speed.
- **Rockets:** gravity does not change a rocket's push, so the server sets the velocity along the look while the rocket flies (a normal rocket = 1.7 blocks per tick, `agility.glide.rocket-speed`).
- **Take-off:** a rocket adds nothing during the climb. It pushes again from the top.
- A speed bonus from holding something counts too (a dagger in hand).
- Because you really go faster, hitting a wall hurts more, and a Dive Bomb is easier to reach.
- **Slow Falling:** vanilla limits gravity, so there is no gliding bonus while falling with it.
- **Technical limit:** Minecraft caps gravity at 1 (12.5 times normal), so gliding stops getting faster above +1150%.

# Charged Jump: small decisions (#963)

- Numbers: `config/charged_jump.yml`. It has **no Job yet**, like Ground Slam.
- The charge counts while sneaking **on the ground**, on foot. Not on a ladder, in water or lava, or riding. In the air it stops and starts again from 0 on landing.
- Only full half seconds count. Under 0.5 s the jump is a normal sneak jump.
- The blocks are added to a normal jump (about 1.25 blocks, more with Jump Boost).
- **Server limit:** Paper caps one push at 4 blocks per tick, so one push is at most 3.9: about 60 blocks. Higher jumps push again every tick on the way up.
- The launch goes straight up.
- No "flying" kick during the climb. Sneaking again during the climb ends the pushes (for Ground Slam).
- With Moon Jump the same charge goes higher.
- Fall damage is vanilla.
- Look: from 0.5 s, a ring at the feet grows and a note rises (full at 10 s, then stays). The takeoff is a burst of wind, louder with the height.

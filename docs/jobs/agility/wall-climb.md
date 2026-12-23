# Wall Climb (#968)

`wall_climb`: chestplate, **Legendary**, passive, no Rank, **no time limit** (Alfred, 2026-12-23).

## Rule
- **A wall is a ladder** (Alfred): ladder speed, release forward = slide down slowly, sneak = stay, no fall damage.
- Walk or jump into a wall and hold forward. Any solid wall, on the player only, never on a mount.
- The climb **starts** only on a wall at least 2 blocks high. A single block does not change.

## Method (#953, chosen by Alfred)
- The climber is sent a **vine with no face** in the cells along the wall (`PrivateDisplays.fakeBlock`). Their own game does the climbing. No server push.
- **Invisible:** the pack's `minecraft:blockstates/vine.json` draws nothing for a vine with no face. A real vine always has a face, so it looks the same.
- A vine is never put where the climber's eyes are.

## Small decisions
- Numbers (reach, look angle, fall limit, timings): `config/wall_climb.yml`.
- Climbing gives Agility XP as climbing.
- On the wall, Space climbs: no Double Jump, no wings.
- On the wall, sneak stays: no Ground Slam.
- Nothing while gliding, flying, riding or in water.
- A fall only stops counting once the ladder has slowed it down.
- Particles of the wall's block and a spider step, on the grab and while going up.

## Known limits
- The game's thin black selection box can show around the invisible vine (looking down past the feet), and it catches clicks there. A pack cannot hide it.
- With a very high ping (over about 250 ms) the climb can stutter.
- Without the resource pack, the climber sees the vines.

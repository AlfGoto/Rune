# Quicksand: decisions taken while building

The design is in [quicksand.md](quicksand.md). Numbers: `config/quicksand.yml`.

- **Cast:** the circle is where you look, on top of a block, up to 16 blocks. Else under your feet (up to 3 blocks down). No ground = refused, no cooldown.
- **Cooldown:** starts even when no mob was caught.
- **Sand shown:** 2 s (until the last mob has sunk), to players within 48 blocks at the click. Then only the dust bubbles stay.
- **Catch:** for 1 s. Each mob sinks for 1 s from the moment it is caught, then stays under for the full time, then climbs for 0.5 s.
- **Under:** the mob is hidden, silent, without AI, cannot burn or despawn. `/kill` still works.
- **Never swallowed:** also mobs in a vehicle, leashed mobs, Shulkers, Vexes, tamed animals.
- **Jockeys:** the rider gets off. It sinks only if it lands in the circle in time.
- **A block placed where it sank:** it climbs out on top of it.
- **Chunk unload:** the mob is back at once. It does not sink again.

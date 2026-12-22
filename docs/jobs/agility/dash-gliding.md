# Dash while gliding: small decisions (#961)

- Numbers: `config/runes.yml`, `runes.dash`.
- **Space while gliding** = a rocket boost (`fireworkBoost`, a plain rocket: no item used, no damage). It lasts as long as that rocket (about 1 to 1.5 s).
- Rank 1 is a vanilla rocket. Above it, the server also sets the speed along the look while the rocket flies (a normal rocket = 1.7 blocks per tick).
- Several sources: their speeds add up (140% + 180% = 320%), the shortest cooldown counts.
- Same cooldown as the Dash on foot: one starts it, both wait.
- **The press that opens the wings never boosts:** Space does nothing for 3 ticks after they open.
- **No boost while Take-off is climbing** (the climb would overwrite it): no cooldown starts. It works again at the top.
- No boost while sneaking, like on foot.
- Any wings count (vanilla elytra, Elytra Rune).
- Look: a burst of air and blue flames, on top of the rocket's trail.

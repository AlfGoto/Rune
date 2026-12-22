# Take-off: small decisions (#971)

- Numbers: `config/take_off.yml`. It has **no Job yet**, like Dive Bomb.
- It fires when the wings open, so it needs wings (the Elytra Rune, later Icarus). Double Jump keeps them shut while a jump is left.
- The climb goes **straight up** and takes about 1 to 2 s. The player cannot steer until the top, then glides.
- The height is the same wherever the player looks. A high ping can add a block or two.
- A ceiling stops the climb (no damage).
- "Until landing" = standing on a solid block, like Double Jump. Water does not count.
- The press that opens the wings is never also a press "while gliding" (`KeyReader`), so it never dashes.
- **No Dash during the climb** (`Launches`). Dash works again once the climb ends.
- Look: flames under the feet and behind, a rocket roar.

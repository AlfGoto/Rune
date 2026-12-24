# Arrows that never fall

- **You need to:** make arrows fly without gravity.
- **Use:** Bind the effect `arrow_no_gravity` (`gameplay.weapons.FlatArrows`): player shots, Multishot copies and weapon copies get it, and a stray arrow is removed after a while.
- **Never:** Your own `setGravity(false)` (the arrow would fly for ever).

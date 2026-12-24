# The side a player mines

- **You need to:** know which side of a block the player mines (a tunnel, a flat square).
- **Use:** make the listener extend `MinedFaceListener` (`gameplay.veins`): `takeFace(player)` in the break event, `lookFace(player)` when it is null. See `TunnelerListener`.
- **Never:** your own `PlayerInteractEvent` map of faces.

# Movement keys

- **You need to:** react to a movement key: double-tap, Space, sneak held.
- **Use:** `KeyReader` (`foundations.input`, config `input.double-tap-ms`): listen to `DoubleTapEvent` (direction, `sneaking`) or `JumpPressEvent` (`where`: ground / air / water / boat / mount / gliding, `sneakSeconds`; gliding = the wings were already open, the press that opens them is air); `sneakSeconds(player)` for a charge. `Direction.heading(yaw)` = the flat vector of a key. Needs `KeyReaderModule` in `dependsOn()`.
- **Never:** a `PlayerInputEvent` handler, your own tap timer.

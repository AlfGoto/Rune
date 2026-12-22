# Elytra: small decisions (#970)

- Numbers: `config/runes.yml`. It has **no Job yet**, like Ground Slam.
- The chestplate gets the vanilla `glider` component, written at every redraw. The game does the rest.
- **As a vanilla elytra, the wings stop at 1 durability left**, so gliding alone never makes the chestplate Broken.
- **Wings show only while gliding** (#974). A vanilla wings layer also shows on the ground, so the worn chestplate takes a second equipment file, `<asset>_gliding` (the same chestplate + the wings), only in the air.
  - Every Rune chestplate has one. A new armor line: run `export_all.py agility` (a test fails without it).
  - The other chestplates get the Elytra Rune wings. Icarus gets its own (`icarus_gliding`, ready for when it is built).
  - Only the look changes. It is undone when the glide ends, or the piece is taken off, dropped, or the player dies or quits (and on join, after a crash).
- With Double Jump, the wings open once no jump is left.

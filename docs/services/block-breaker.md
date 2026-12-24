# Break extra blocks

- **You need to:** break extra blocks (area, vein, Boomerang, Allay).
- **Use:** `BlockBreaker.breakAll(player, blocks, Options.EFFECT / TOOL / ALLAY)`. Start check: `BlockBreaker.startsArea(event)`. It spreads big breaks over ticks (D43).
- **Never:** `player.breakBlock` in a loop, `breakNaturally`, your own guard.

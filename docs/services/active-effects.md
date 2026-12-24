# Active Effects

- **You need to:** read the value of a Rune or Trait on a player (or only the held tool).
- **Use:** `ActiveEffects.total(player, id)`; per armor piece: `perPiece`; held tool only: `tool(player)`.
- **Never:** `loadout.sources(…)` + `Stacking.total` in a listener.

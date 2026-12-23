# Crossbow with rockets in the off-hand (#1022, 2026-12-23)

The off-hand is where a player holds rockets to load a crossbow. So there they are **ammo**, not an item with its own use.

This is an exception to the off-hand list in `docs/design-decisions.md` ("Active Runes"), where a firework blocks every skill.

- **Crossbow in the main hand + rockets in the off-hand:** sneak + right-click fires the Active Runes, as with bolts.
- The Laser Rune's plain right-click fires the beam, as usual.
- **No right-click launches the off-hand rocket** (air, block, gliding). Only the crossbow may load it.
- Any other main hand (pickaxe, sword, bow, wand...): no change. Any other off-hand item: no change.

## Small decisions

- **Loading stays vanilla:** holding sneak + right-click on an empty crossbow still loads the rocket, as it loads a bolt.
- A loaded crossbow also shoots on sneak + right-click, as before.
- The rule is in one place: `OffHandPriority.isAmmo`. `Triggers` also denies the off-hand use of ammo, as a server-side guard (the vanilla client already gives the click to the crossbow).

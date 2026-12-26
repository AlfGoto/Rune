# Sword combos

Alfred, 2026-12-24. **A Rune never needs another Rune, but the cool combos must work.**
Code: `content.runes.SwordCombosModule`, `gameplay.weapons.SwordBudget`, `gameplay.woodcutting.ThrownSwordHooks`.
Numbers: `config/sword_combos.yml` (`runes.sword_combos`).

## Veinstrike starts from every weapon hit

- Sources: the player's full swing, Blade Orbit, sword Turret, Allay Squire (all weapon copy hits), a thrown Rune trident.
- **The thrown Boomerang and each Multishot copy** too. Their hit runs inside the weapon's copy, so Veinstrike (and every copy effect) sees it.
- Sword Arrow is not part of this.
- The per-tick limit of Veinstrike (`max-hits-per-tick`) still holds.

## Blade Orbit follows the thrown sword

- A Boomerang sword with Blade Orbit carries its **own orbit** while it flies. Each Multishot copy has its own too.
- The orbit hits what it touches, with its own hit limit (one key per flight), like a Turret.
- The orbit is gone when the sword lands (or the flight is cut short).

## Blade Orbit turns around the parked Flying Sword

- The parked sword has its own orbit, **whatever the player holds**, until it is taken back.
- The copy of the sword is taken when the flight starts.
- Centre = the top of the parked sword.

## Never lag: caps (`SwordBudget`)

Only orbits around thrown or parked swords count. Blade Orbit on the player is not counted.

- 8 swords around one thrown or parked sword (`max-swords-per-orbit`).
- 24 swords per player (`max-swords-per-player`).
- 64 swords on the whole server (`max-swords-in-air`).
- An orbit that finds no room gets fewer swords (or none) and takes them as soon as another orbit ends.

## Decisions taken while building

- Test item `test_sword_combo`: 4 slots, Capacity 19 (Veinstrike 8 + Boomerang 5 + Blade Orbit rank 2 (3) + Multishot 3).

- The orbit uses the shared `BladeOrbits` engine, one key per thrown flight (`BladeOrbits.key(flight, "thrown")`) and one per parked sword.
- No new text and no new look: the existing orbit and Veinstrike looks are used. So no new lang file.
- A hook interface (`ThrownSwordHooks`) lets `Boomerang` stay free of Rune code.

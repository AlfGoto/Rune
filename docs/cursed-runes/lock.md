# Cursed: the curse locks (#1078)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`, "The curse locks".

## The clock

- Length: `curse-lock.ticks` (36,000), in `config/curse_lock.yml`.
- Both clocks are the **main world's**, wherever the player is.
- **Sleeping:** the full time jumps, so the night skipped counts.
- **"30 minutes of play" = the main world's game time:** ticks the server ran, even with the player offline.
- The lock ends when **either** clock has run long enough, so a stopped or turned back clock never locks longer.

## Upgrade

- The craft is refused only **while the Rune is still locked**. After that it goes back to the inventory like any Rune.
- **Locked Runes are placed first**, so a normal Rune is the one given back.

## Feedback

- The time left is in minutes (rounded up), then in seconds under one minute.
- The menu shows the time left when it opens. It does not count down.
- **No particles, sounds or textures.**

## In code

- `CurseLock` is a Loadout guard (`docs/services/loadout-guard.md`).
- When the Rune was installed is saved next to the Loadout (item or player). The way Runes are saved does not change.

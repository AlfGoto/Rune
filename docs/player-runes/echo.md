# Echo (2026-12-24, Alfred, #1073)

**Echo** (FR: Écho). Your Active Runes fire a second time.

- `echo`, **Legendary, passive, Fit `PLAYER`, Max Rank 1**, no Job.
- Numbers: `config/echo.yml` (`runes.echo.delay-seconds` = 1).
- Code: `gameplay.playerrunes.EchoRune`, registered by `content.runes.EchoModule`.

## Rules

- Works on every Active Rune of the held tool or weapon (the ones `ActiveRunes` fires).
- 1 s after the Rune ran, it runs again **by itself, for free**.
- The echo **aims again**: it goes where the player looks at that moment.
- Full strength. It starts no cooldown, shows no message, and never echoes itself.
- A click that did nothing (nothing to aim at, on cooldown) has no echo.
- An echo with nothing to aim at is lost.
- A Cursed price is not paid again (`docs/cursed-runes.md`).

## Runes that last

The 1 s counts from the **end** of the first one.

| Rune | It runs while |
|---|---|
| Blast Mine, Great Blast | the armed window is open |
| Boomerang | the weapon is flying (and, for a sword, until it may be thrown again) |

Great Fell and Great Dig are instant: their echo comes 1 s after the click.

## No echo

- **A second click turns it off:** Turret, Worm Form, Flying Sword.
- **Own button** (Dash, Ground Slam...): not fired by `ActiveRunes`, so no echo.
- Tree Dash, Ore Dash and Dig Dash are right-click Runes: they echo.
- Trait clicks are not Runes: no echo.

A new Active Rune says it in its own module: `RuneSpec.noEcho()`, or `runningWhile(…)` if it lasts.

## Cancelled

The waiting echo is dropped when the player:

- no longer holds the tool (another slot, even for a moment; dropped; moved),
- dies, leaves or changes world.

## Look

`visuals.feedback.EchoLook`: a soft amethyst sound and a ring of pale particles around the player.

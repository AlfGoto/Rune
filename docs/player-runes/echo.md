# Echo (2026-12-24, Alfred, #1073)

**Echo** (FR: Écho). Your Active Runes fire a second time.

- `echo`, **Legendary, passive, Fit `PLAYER`, Max Rank 1**, no Job.
- Numbers: `config/echo.yml` (`runes.echo.delay-seconds` = 0.5).
- Code: the service `gameplay.runes.Echoes` (`docs/services/echoes.md`), provided by `content.runes.EchoModule`.

## Rules

- Works on **every Active Rune**, whatever its button.
- Each trigger calls `Echoes.fired` right after its Rune really fired.
- 0.5 s later the Rune runs again **by itself, for free**.
- Full strength. It starts no cooldown, shows no message, and never echoes itself.
- A click that did nothing (nothing to aim at, on cooldown) has no echo.
- An echo that cannot run (wrong state, nothing to aim at) is lost, with no message.
- Dropped on death, quit and world change.
- A Cursed price is not paid again (`docs/cursed-runes.md`).

## What each echo does

| Trigger | The echo |
|---|---|
| Right-click Runes (`ActiveRunes`) | same Rune again, aimed where the player looks now. Lost if the held item no longer has that Rune |
| Dash on foot | same tapped direction, from the current look |
| Dash gliding | a second boost, if still gliding |
| Dash in a boat or on a mount | a second push, if still riding. For the boat, after the first turbo ends |
| Ground Slam | a second impact where the player stands, same damage and radius |
| Charged Jump | the same launch, after the first climb ends |
| Take-off | the same climb, after the first one ends, if still gliding |

The Dash built into the Gale chestplate uses the same code, so it echoes too.

## Runes that last

The 0.5 s counts from the **end** of the first one (`RuneSpec.runningWhile`).

| Rune | It runs while |
|---|---|
| Blast Mine, Great Blast | the armed window is open |
| Boomerang | the weapon is flying (and, for a sword, until it may be thrown again) |
| Dash in a boat, Charged Jump, Take-off | the first turbo or climb goes on |

Great Fell and Great Dig are instant: their echo comes 0.5 s after the click.

## No echo

- **A second use turns it off:** Turret, Worm Form, Flying Sword (`RuneSpec.noEcho()`).
- Passive Runes (Double Jump, Dive Bomb…) and Trait clicks are not Active Runes.

## Look

`visuals.feedback.EchoLook`: a soft amethyst sound and a ring of pale particles around the player. It plays when the echo did something.

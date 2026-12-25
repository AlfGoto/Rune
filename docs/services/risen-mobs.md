# Risen mobs

- **You need to:** pick or hit mobs without touching the allies raised by the Necromancer Rune.
- **Use:** `RisenMobs` (`gameplay.combat`): `isAlly`, `isTraitor`, `isRisen`, `ownerOf`. An ally is also an `IgnoredMobs` mob, so any picker that already skips `IgnoredMobs.isIgnored` skips allies for free.
- **Never:** Your own tag for mobs raised by a Rune. A new picker that does not use `IgnoredMobs.isIgnored`.
- Details: `docs/cursed-runes/necromancer.md`.

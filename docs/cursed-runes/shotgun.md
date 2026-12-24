# Cursed: Shotgun (#1089)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Fit:** a new `Fit.WAND` (wands only). A wand also keeps `BOW_LIKE`, so bow Runes still fit it.
- **Numbers (Rank 1 / 2 / 3):** beams +4 / +7 / +10, range -40 / -55 / -70%, cone 30 / 45 / 60 degrees wide.
- **All beams go in the cone,** the base beam too: none keeps the exact aim. Each beam takes a random spot of the cone.
- **Beams add up:** 1 + Multishot (Barrage is the same effect) + Shotgun, never more than 24.
- **Range malus:** applied last, over the Trait range and every range bonus.
- Every beam resets the mob's hit delay: up close, all beams on one mob count.
- Look: a blast sound, smoke and a puff at the wand (`ShotgunLook`). The beams keep the wand's colour and thickness (placeholder for "short thick beams").
- Textures: placeholder until #1087.

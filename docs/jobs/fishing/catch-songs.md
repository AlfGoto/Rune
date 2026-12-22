# Catch songs: bite song and loot songs (#920)

The rule: `../fishing.md`, "How a catch works". Small decisions, can be tuned.

Code: `gameplay.fishing.CatchSongs` (**when**), `visuals.feedback.FishingSongLook` (**what**: every note and particle).

## Bite song
- One low "dong" (note block bass) when the fish bites, then every 8 ticks (`fishing.song.bite-interval-ticks`).
- **Only the fisher hears it.**
- It stops when the player reels in, when the fish gets away, or when the line is gone.

## Loot song
- **Heard by players near the fisher** (about 16 blocks). The notes follow the fisher.
- The Rarity is the one the loot table gives (`loot.md`), also for a vanilla item. Not the XP Rarity.
- Several catches in the same tick: only the best one plays (for the Bountiful rods).

| Rarity | Melody | Length | Particles at the bobber (Rarity colour) |
|---|---|---|---|
| Common | one ding | instant | small puff |
| Uncommon | 3 notes going up | 0.3 s | bigger puff |
| Rare | 5 notes and a chime | 0.7 s | puff and a ring |
| Epic | arpeggio, then a chord | 1.1 s | more, plus white sparks |
| Legendary | a small melody, final chord | 2.5 s | the most, plus a totem burst |

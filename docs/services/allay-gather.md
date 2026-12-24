# An Allay Rune that does one block per trip

- **You need to:** make an Allay Rune that works on one block per trip (mine, dig, harvest, grow).
- **Use:** `AllayGather.register(ctx, id, fit, job, held, work)` (`content.runes`). `Work` says which blocks (`isTarget`), where the Allay flies (`spot`), what it does (`act`) and which tools can't work (`canUse`: Broken). Done for you: the Rune, its cooldown per Rank, the scan spread over ticks, the nearest target, the check on arrival, the tool anywhere in the hotbar or offhand, the effect look. Config `runes.<id>`: copy `allay_miner`. See `AllayGardenerModule`, the shortest one.
- **Never:** your own scan, beat or trip.

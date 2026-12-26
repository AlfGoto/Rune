# Extra catches

- **You need to:** give more than one catch per reel-in (a rod Trait or a Rune).
- **Use:** bind the effect `extra_catch` (`FishingStatsModule.EXTRA_CATCH`, `gameplay.fishing`), in %. A bonus that is not on the rod: `FishingLoot.addExtraCatchChance`. The rest is done: 3 catches at most, XP, Quests, one song.
- **Sure catches:** `FishingLoot.addSureExtraCatches(player -> n)` gives n extra catches that always come, over the cap of 2 (Greed).
- **Never:** spawn your own fished item or roll the loot again in a listener.

# Cursed: Feral Allay (#1086)

Small decisions taken while building. The design: `docs/cursed-runes.md`.

- **Alone:** every 3 s (shorter with the speed) the Allay flies to the nearest hostile mob within 12 blocks and bites it for 4 health.
- **Faster:** `AllayService.speedFactor` (x2 / x3 / x4). It speeds up the flight of every trip and the cooldowns of Miner, Digger, Harvester, Gardener and Medic.
- **Not faster:** Guardian, Marksman, Squire, Prospector, Collector (they run on their own beat). To tune later.
- **Bite on the player:** after any Allay trip action (including its own bite), 5%. 1 / 2 / 3 hearts. Health is set directly and at least 1 is left: never deadly.
- Look: red dust and dark smoke (`FeralAllayLook`). Textures: the existing placeholder logo.

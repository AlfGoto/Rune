# Cursed: Feral Allay (#1086)

Small decisions taken while building. The design: `docs/cursed-runes.md`.

- **Alone:** every 3 s (shorter with the speed) the Allay flies to the nearest hostile mob within 12 blocks and bites it for 4 health.
- **Faster:** `AllayService.speedFactor` (x2 / x3 / x4). It speeds up the flight of every trip and the beat of every Allay Rune: Miner, Digger, Harvester, Gardener, Medic (cooldowns), Guardian (zap wait), Marksman and Squire (draw and bolt gap), Prospector (scan wait).
- **Not faster:** Collector, Forester, Leaf Clearer. They have no beat of their own: they react to a drop or a felled tree.
- **Bite on the player:** after any Allay trip action (including its own bite), 5%. 1 / 2 / 3 hearts. Health is set directly and at least 1 is left: never deadly.
- Look: red dust and dark smoke (`FeralAllayLook`). Textures: the existing placeholder logo.

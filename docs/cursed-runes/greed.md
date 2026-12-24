# Cursed: Greed (#1085)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Fits:** pickaxe, axe, shovel, hoe, sword-like and bow-like weapons, fishing rod.
- **Drops x2 / x3 / x4** (`drops` 2 + `drops-per-rank` 1 in `config/greed.yml`).
- **Blocks:** a step of the `DropPipeline` (Multiply). A placed block never multiplies (`origin.mayMultiply()`). Finds and Caches are not in the drop event, so Greed never sees them. Rune items (Runes, Blueprints, Relics, gear) are skipped.
- **Mob loot:** read from the weapon that made the kill (`KillWeapon`), before Smelt and Magnet. Mobs only: a player's death drops are never touched. Rune items are skipped.
- **Rods:** `catches-per-rank` (1) sure extra catches per Rank, its own key in `config/greed.yml` (`FishingLoot.addSureExtraCatches`), over the cap of 2 extra catches of the chance Traits. So Rank 3 = 4 catches.
- **Wear x5 / x10 / x15 (decided):** "5 / 10 / 15 times faster" means the wear is multiplied by N. It is a `PlayerItemDamageEvent` listener after Unbreaking (HIGHEST, Unbreaking is HIGH), so Unbreaking spares first and Greed multiplies what is left. The Broken check is also HIGHEST (order not fixed), so Greed never takes the last durability: it stops one point short and the next hit goes to Broken. The tool is never destroyed.
- **Not covered:** wear that Runes handle themselves (the wand's own durability).
- Look (`GreedLook`): a few green sparks and an orb chime when a block's drops are multiplied. **Placeholder.**
- Textures: the `greed` item models and logo already exist (`pack/assets/rune/items/greed.json`, `greed_1..3`).

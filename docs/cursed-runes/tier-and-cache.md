# Cursed: the tier and the Cursed Cache (#1077)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

## The tier in code

- `Rarity.CURSED` is the last value of the `Rarity` enum, in vanilla dark red.
- **It is not one of the five.** Code that picks, counts or lists Rarities uses `Rarity.normal()` (`docs/services/cursed.md`).
- Config lists of 5 numbers stay lists of 5 numbers.
- `Rarity.fromId("cursed")` gives nothing: config, Quests and loot commands can't name it.
- Gear can't be Cursed (the item refuses to be built).
- Capacity Cost: `capacity.rune-cost.cursed` (2). A Cursed Rune can't override it.
- French name: **Maudit**.

## The Cursed Cache

- Item `rune_cache_cursed`, loot table `cursed_cache`: one roll, one Cursed Rune, Rank 1.
- No Job. `/rune give cache cursed` (a Job word is ignored).
- How often each Cursed Rune comes out: `rune-drops.weights`, like every Rune.
- **Reel:** it spins past Cursed Runes only, with no near miss (nothing is better).
- **Sound:** every reel sound 0.6× lower, a wither groan and a bell at the reveal. On opening, a warden heartbeat, a low curse, souls and dark red dust (`CursedCacheLook`).

## `test_cursed`

- Hidden, no effect, 2 Ranks, fits the player.
- **The Cache gives it only while no real Cursed Rune exists.** The first real one removes it from the pool.

## Textures

- Stone, gem, Cache and reel images: `docs/art-direction.md`, "Cursed Runes".
- `test_cursed` puts the Wither logo on the Cursed stone. Its item and model files are written by hand.

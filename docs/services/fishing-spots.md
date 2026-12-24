# Fishing Spots

- **You need to:** find, create or change Fishing Spots.
- **Use:** `ctx.get(FishingSpots.class)` (`gameplay.fishing`): `at(location)` = the spot a bobber is in (its `family()`), `create(player, location)`, `addExtraSpots` / `addDurationBonus` (Spot Runes; the best player around wins), `extraSpots` / `durationFactor`. Numbers in `config/fishing.yml`. Nothing bites outside a spot: a feature that reacts to a catch needs no check of its own.
- **Never:** Your own spot list, particles or bite check.

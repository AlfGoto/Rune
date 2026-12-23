# Fishing Spots: build decisions

The rules are in `../fishing.md`, "Fishing Spots". Numbers: `fishing.spots` in `config/fishing.yml`. Small decisions, can be tuned.

## Rod in hand (#929, Alfred, 2026-12-22)
- **A new spot only appears around a player holding a fishing rod or a Trident.** Any rod (vanilla or Rune), main hand or off hand.
- The Trident (#1025, Alfred, 2026-12-23): the Rune one, either hand, same number and timing. See `trident-fishing.md`.
- No rod or Trident = no water search for that player (cheaper for the server).
- Spots already there stay until their normal end. Swapping items removes, resets and speeds up nothing.
- A player without a rod still sees the spots, and keeps them alive by being near.
- The Spot Runes keep their own rule: main hand only.

## One by one (#929)
- Between two starts, two ends, or a start and an end: 3 to 6 s (random).
- With more spots (Frequent Spots) the wait shrinks in proportion, never under 1 s.
- This counts for all spots a same player could see (two spots up to 64 blocks apart).
- A spot's end is pushed a few seconds later if needed.
- Spots nobody is near may all disappear together (nobody sees it).

## Surface water (#929)
- Rivers, lakes and swamps use the Oceans family: same look, same loot. No new family.
- Open to the sky = no solid block or water above. Leaves do not count, so a tree over a river does not block a spot.
- All 3x3 columns must be open to the sky.

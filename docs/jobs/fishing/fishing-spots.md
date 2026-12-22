# Fishing Spots: build decisions

The rules are in `../fishing.md`, "Fishing Spots". Numbers: `fishing.spots` in `config/fishing.yml`. Small decisions, can be tuned.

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

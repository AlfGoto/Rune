# Leviathan and the Golden Spot (#937)

The rules are in `../fishing.md`, "Relic". Numbers: `config/leviathan.yml`. Small decisions, can be tuned.

## The rod
- `leviathan`: Legendary Rune rod, durability, Rune slots and Capacity of its Rarity. No recipe, no Blueprint.
- Held particles: water drips and a rare gold spark.

## Fishing it up
- Fishing Level **25+**, any Fishing Spot, any rod. It can come again (no "already owned" rule).
- Its own kind of catch (`relics`): **0.05%** of catches, about 1 in 2000.
- **Luck does not change it** (luck never changes the share of a kind).
- Below Level 25, its share goes to the other kinds.

## Golden Spot
- Each catch with Leviathan **in the main hand**: **15%** chance.
- The catch that starts it is not helped.
- **60 s**, even if the spot was about to disappear, and even if everyone leaves. A spot with more time left keeps it.
- Already golden: no restart, no extra time.
- The spot already gone when the player reels in: no gold.
- Drained or frozen water still removes it.
- **Luck +100%** for every catch there, any rod. It adds to the player's own luck.
- **Fish come 2x faster** (#1018), for every player there, any rod:
  - The wait for a bite and the swim to the bobber. The time to right-click does not change.
  - It multiplies with the rod and its Runes. Their minimum wait does not limit it.
  - A line already waiting speeds up when the spot turns gold, and goes back to normal after.
- **Better kinds of catch** (#1018). Luck still never changes the share of a kind.

| Kind | Normal | Golden Spot |
|---|---|---|
| Runes | 10 | 20 |
| Useful items | 13 | 26 |
| Finds | 2 | 4 |
| Rod Blueprints | 1 | 2 |
| Junk | 4 | 0 |
| Fish | 70 | 48 (what is left) |
| Relics | 0.05 | 0.05 |

- A kind with nothing to give still leaves its share to the others. Fish are counted from the kinds that can come, so "x2" stays x2.
- Look: double gold ring and gold sparks. A bell and a fanfare when it starts.

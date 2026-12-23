# Fish sizes (#923)

Rule: `../fishing.md`, "Fish". The size is the Rarity.
Code: `gameplay.fishing.SizedFish`, `content.rewards.FishContentModule` and `NetherFishModule` (the kinds), `visuals.fishing` (tooltip).

## Odds (small decision, `fishing.fish-sizes` in `config/fish_sizes.yml`)

| Small (Common) | Medium (Uncommon) | Big (Rare) | Huge (Epic) | Giant (Legendary) |
|---|---|---|---|---|
| 60% | 27% | 10% | 2.5% | 0.5% |

- The kind of fish is rolled with the vanilla odds. The size does not change them.
- Luck brings bigger fish (`loot.md`, "Luck").
- Fishing XP follows the Rarity (`../fishing.md`, "Job XP").

## The item (small decisions)

- Id = `<size>_<kind>`, e.g. `small_cod`, `giant_tropical_fish` (`/rune give small_cod`).
- Name = the kind only ("Cod"), in the Rarity colour. The tooltip shows the Rarity and "Size: Small".
- It is the vanilla item, with the vanilla look. The Nether fish are not: `lava-fishing.md`, "Loot".

## Vanilla uses

A vanilla kind of fish works like a normal fish:
- Eating (a pufferfish still poisons).
- Cats, ocelots and dolphins.
- Fisherman trades.
- Brewing with a pufferfish.

Does not work:
- A sized fish does not stack with a plain vanilla fish (from a mob or a chest).
- The fisherman trade that gives cooked fish back gives a plain one: the size is lost.
- A bigger fish feeds no more than a small one.

Cooking keeps the kind and the size: `cooked-fish.md`.

# Cooked fish (#924)

Rule: `../fishing.md`, "Fish" (effects and strength per Rarity).
Code: `gameplay.fishing.CookedFishModule` (recipes, eating), `SizedFish.add` (the effect of a kind).
Numbers: `config/cooked_fish.yml`.

## The item (small decisions)

- Id = `<size>_cooked_<kind>`, e.g. `big_cooked_salmon`.
- Name "Cooked Salmon", in the Rarity colour. The tooltip shows the Rarity, the size, "When eaten:" and "Speed II (2:00)".
- A cooked salmon is the vanilla cooked salmon. **Every other fish is a vanilla cooked cod** (same food value), with its own look.
- Cooking takes the vanilla time and XP of a cod.

## Small decisions

- **Only fished fish get an effect.** A plain vanilla tropical fish or pufferfish still cannot be cooked (it has no Rarity).
- Vanilla hunger rules: a full player cannot eat it.
- The fisherman trade that gives cooked fish back still gives a plain one.

## Known limit

A furnace or smoker that last cooked a **plain** cod or salmon keeps the vanilla recipe. It still cooks a fished one right, but only one at a time: the next one waits until the output is taken.

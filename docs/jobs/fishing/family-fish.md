# Ocean and cave fish (#925)

Rule: `../fishing.md`, "Fish" (where each one is fished, and its effect).
Code: `content.rewards.FamilyFishModule`. Numbers: `fishing.family-fish` in `config/family_fish.yml`.
Sizes: `fish-sizes.md`. Cooking: `cooked-fish.md`.

## Small decisions (can be tuned)

- Ids: `tuna`, `flying_fish`, `sailfish` (oceans), `glowfin`, `crystal_blindfish`, `mosscarp` (caves), with a size in front (`/rune give small_tuna`).
- **For vanilla, each one is a cod**: it can be eaten raw, fed to cats and sold to the fisherman. Cooked, it is a cooked cod.
- Weights, against Cod 60, Salmon 25, Pufferfish 13, Tropical Fish 2:

| Oceans | Caves | Weight | Share of the fish |
|---|---|---|---|
| Tuna | Glowfin | 20 | about 14% |
| Flying Fish | Crystal Blindfish | 15 | about 10% |
| Sailfish | Mosscarp | 10 | about 7% |

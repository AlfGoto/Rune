# Sized fish

- **You need to:** add a kind of fish, or know the kind and size of a fish item.
- **Use:** `ctx.get(SizedFish.class)` (`gameplay.fishing`): `add(kind, material, weight, families, effect)` makes the 5 sizes, raw and cooked, and their loot entries (cooking and eating come by themselves), `of(itemId)` / `cookedOf(itemId)` give the kind and `FishSize` (its Rarity). Needs `SizedFishModule` in `dependsOn()`.
- **Never:** your own size tag on an item, or one loot entry per size written by hand.

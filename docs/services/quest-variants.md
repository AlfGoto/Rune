# Quest variants

- **You need to:** have one Quest Type whose Quests ask for different things, picked at the draw (fish in the oceans, caves or Nether).
- **Use:** `QuestType.withVariants(ids, (player, id) -> offered)` with `QuestObjective.byVariant((event, id) -> …)` (`gameplay.quests`). The variant is kept with the Quest; its name key is `rune.quest.<type>.<id>`.
- **Never:** one Quest Type per value, or your own stored choice.

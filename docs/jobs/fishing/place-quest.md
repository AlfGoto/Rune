# Fishing Place Quest: build decisions

The rules are in `../fishing.md`, "Quests". Numbers: `config/fish_place_quest.yml`. Code: `content.quests.FishPlaceQuestModule`. Small decisions, can be tuned.

- Quest Type `fish_place`: 10 catches in one spot family (times the Tier multiplier).
- The family is picked at random when the Quest is drawn, and stays with that Quest.
- Every catch counts, junk too. The family is the one of the spot where the fish bit.
- The Quest says where to fish: "Fish under open sky" (the Oceans family: any surface water), "Fish in a cave", "Fish in the Nether".
- **The Nether** is only picked if a rod with the lava fishing effect is in the inventory at the draw (not Broken).
  - The Quest then stays, even if the player loses that rod. They can reroll it.
  - `/rune debug quest set` follows the same rule.
- To fish in lava, the rod must be in the **main hand** (lava fishing rule). The draw only needs it in the inventory.

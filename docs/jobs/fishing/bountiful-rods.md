# Bountiful rods: build decisions

The line is in `../fishing.md`, "Rods". Numbers: `config/bountiful_rods.yml`. Code: `content.items.BountifulRodsModule`. Small decisions, can be tuned.

| Rod | Rarity | Extra catch | Recipe |
|---|---|---|---|
| `twin_rod` | Common | 20% | 3 string, 1 vanilla fishing rod |
| `trawler_rod` | Uncommon | 40% | Twin Rod, 2 leads, 1 Reinforced Handle |
| `shoal_rod` | Rare | 70% | Trawler Rod, 2 Glowing Scales, 1 Gem Setting |
| `maelstrom_rod` | Epic | 120% | Shoal Rod, 3 Glowing Scales, 2 Abyssal Plates, 1 nautilus shell |

Grids (top row first):
- Twin: `SSS / _R_`
- Trawler: `L_L / HR_`
- Shoal: `SGS / _R_`
- Maelstrom: `SNS / PRP / _S_`

## Extra catches
- Effect `extra_catch`. Above 100%, one extra is sure and the rest is the chance of a second one. **3 catches at most.**
- Under 100%, a reel-in gives 1 or 2 catches. So only the Maelstrom Rod gives 3.
- Each extra catch is a full catch: its own loot roll, XP, Quest progress and **Rod Mastery**.
- One reel-in = 1 durability.
- The items fly out together, a little apart. Same items may join into one pile.
- One loot song: the best Rarity (`catch-songs.md`). Each Find still has its Find sound.
- In lava too: extra items cannot burn.
- Slots, Capacity and durability come from the Rarity.

# Ground Slam: small decisions (#964)

- Numbers: `config/ground_slam.yml`. It has **no Job yet** (like Swiftness and Double Jump).
- Starts on the sneak press, with no ground less than 4 blocks under the feet. Water and lava count as ground.
- Falls straight down at 2.5 blocks per tick. Damage counts **full blocks** from where the slam started.
- Mob armor reduces the damage, like any hit. It is not a melee hit: the held weapon's Runes and Traits add nothing.
- **No impact** (and nothing else happens) if the player lands in water or lava, grabs a ladder, opens wings, flies, teleports, or stops going down for 1 s (slime bounce).
- Look: a dive sound and trail, then rings of cracked ground out to the radius. The sound and debris grow with the height, up to 40 blocks.
- The impact is `Impact.strike` (`gameplay.impact`), shared with Dive Bomb.

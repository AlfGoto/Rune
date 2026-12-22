# Chum: build decisions (#930)

The design is in `../fishing.md`, "Runes". Numbers: `config/chum.yml`. Small decisions, can be tuned.

## Aim
- Sneak + right-click. Like any skill on a rod, it also casts or reels the line.
- The spot goes where the player looks, up to 24 blocks. The water may be a little aside (the shore of a pool).
- It may bring back a spot where one just was, and it does not wait for a quiet moment.
- It adds to the spots already there, even when the player already has 3.
- The spot lives as long as any other (Lasting Spots counts).

## Not a valid place
The action bar says why, and no cooldown starts: no water in reach, less than 3x3, not 2 deep, something over the water, not under the open sky (outside cave biomes), or a spot already there.

Lava: nothing yet. It comes with lava fishing, only for a rod that can fish in lava.

## Cooldown
- 10 / 8 / 6 / 5 minutes (Rank 1 to 4).
- **Recharge never brings it under 4 minutes.**
- **A relog does not reset it** (other cooldowns do). A server restart does.

## Name and look
- French name: Amorce.
- Look: bait flies in an arc into the water, splashes, then particles rise (`visuals.feedback.ChumLook`).

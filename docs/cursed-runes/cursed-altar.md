# Cursed Altar

Design: `docs/cursed-runes.md`, "Cursed Altar". Numbers: `config/cursed_altar.yml`. These are the small decisions taken while building.

## Appearing
- Each Overworld night rolls once (1 in 4). The altar then appears as soon as a player stands at a good place that night.
- A good place: a surface spot 16 to 32 blocks from the player, at most 12 blocks above or below them, Danger Level 30 or more (night bonus included).
- **One altar per world** at a time.
- Gone at the first dawn it sees, unless a fight is on.

## Paying
- **Half of your max health.** You need more than that, or the altar refuses: it never kills you.
- A second click costs nothing: you pay once.
- Nobody can join once wave 3 is on.
- Dying, quitting or changing world takes you out. You can pay again if a wave before the last is still on.
- Walking more than 48 blocks away does not take you out while another payer is close. Come back before the end to get your Cache.

## Fight
- Waves: zombies and skeletons, then spiders, husks and skeletons, then vindicators, wither skeletons and strays.
- Mobs get the spot's Danger Level boost, plus +50% health and +35% damage.
- They don't burn, change into another mob, call help, pick up items, change blocks or use portals.
- A mob more than 24 blocks from the altar is brought back. A mob that vanishes without dying comes back.
- Its mobs never despawn on their own.
- The next wave comes when the last mob of the wave is dead (within 1 second).
- On Peaceful the altar breaks: never a free reward. The blood is still taken.

## The end
- Nobody who paid within 48 blocks = it breaks.
- The chunk of the altar unloads during a fight = it breaks.
- Each living payer within 48 blocks gets one Cursed Cache, in the inventory (dropped if full).

## Debug
- `/rune debug altar`: an altar on the block you look at, by day too, at any Danger Level.

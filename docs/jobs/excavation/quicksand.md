# Quicksand (FR: Sables mouvants)

Alfred, 2026-12-24. An Excavation x Combat Rune: **the ground swallows the mobs, then gives them back.**

- **Epic, Active, shovel, Max Rank 4.** Job: Excavation.
- Right-click the ground (up to 16 blocks away; else at your feet): it turns to quicksand in a circle.
- Every hostile mob standing in it **sinks in 1 s, stays under the ground, then climbs out**.
- **Time under the ground: 4 / 6 / 8 / 10 s. Radius: 3 / 4 / 5 / 6 blocks.**
- **Cooldown 30 s**, from the click. Recharge works on it.
- **Never on a boss:** Ender Dragon, Wither, Warden, Elder Guardian. They walk on it.

## Under the ground

- The mob can't move, attack or shoot, and forgets its target.
- **Nothing can hurt it either.** It is an escape, or a way to split a pack: no damage and no kill.
- It climbs out where it sank, with the same health.
- **A mob is never lost:** plugin stop, crash or chunk unload = it is back on the ground, normal.

## Small decisions

- Only mobs standing on the ground when you click, or walking in during the 1 s. Flying and swimming mobs are safe.
- Never players, pets, Allays or passive animals. Rune Bearers do sink.
- Works on any solid ground. **No block of the world ever changes:** the sand is only shown.
- A shovel with Quicksand stops making paths on right-click, like every tool with an Active Rune (sneaking brings it back).

## Look

- The circle shows as sand that turns slowly like a whirlpool, with falling sand dust going to the centre.
- Mobs sink slowly, with a slow sand sound. A small bubble of dust shows where each one is under the ground.
- They come back in a burst of sand.

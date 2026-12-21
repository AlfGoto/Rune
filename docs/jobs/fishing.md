# Fishing: design (grilling with Alfred, started 2026-12-21)

**Status: design in progress, nothing built.** Terms are in `../../CONTEXT.md`. Numbers live in config and are tuned by playtests.

## Idea
- **A support Job**: anyone can fish, and it feeds Runes to every other Job.
- **A peaceful Job**: a player can do nothing but fish. No mob is ever fished up (postponed, Alfred does not like it for now).
- **Catching must feel really good.** A full "dopamine" pass comes later, for the whole plugin; keep it in mind here.

## Decisions
- **Q1/Q2. Vanilla fishing stays the base.** Wait, bite, right-click. **No fight, no mini-game**: a rare catch is just a rare item.
  - **Bite song:** a small rhythm of low notes plays while the player can right-click to catch.
  - **Loot song:** a simple ding for Common, then longer and more satisfying suites of notes as the Rarity goes up. Vanilla note sounds.
- **Runes are fished directly**, not inside a Rune Cache: the catch is the gacha moment. This changes the rule that a fished enchanted book becomes an Uncommon Rune Cache (`overrides.BookLootListener`).
- **Q3. Fishing Spots.** A player can only fish in a Fishing Spot, shown by particles. Spots appear and disappear over time, so fishing cannot be automated with redstone.
  - **Shared:** every player sees the same spots and can fish there together. Each player rolls their own loot.
  - Runes make spots appear sooner and stay longer.
- **Q4. Where a spot can appear:** at least 3x3 blocks of water (or lava), 2 blocks deep, in an allowed biome.
  - Small decision (Claude): a new spot never appears where the last one just was, so a 3x3 pool cannot hold a permanent spot.
- **Q5. Allowed biomes, three families** (fewer, to keep it simple; rivers and swamps are out for now):
  - **Oceans:** warm, lukewarm, normal, cold, frozen, and their deep versions.
  - **Caves:** Lush Caves, Dripstone Caves, Deep Dark, Sulfur Caves.
  - **Nether:** lava.
  - One shared loot table, plus a few exclusive items per family.
- **Lava fishing** needs a lava rod, or a Rune that gives the same effect to another rod.
- **Rods:** several Rune rods with different effects. Rod Blueprints are fished up, and better rods need rare loot from fishing.
- **Fishing has its own Finds** (rare materials).
- **Fish have a size.** Bigger = better Rarity = rarer. No trophy to display.
- **Cooked fish give potion effects**, stronger with the Rarity of the fish.

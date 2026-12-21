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
  - Runes make spots more frequent and make them stay longer (Q10).
- **Q4. Where a spot can appear:** at least 3x3 blocks of water (or lava), 2 blocks deep, in an allowed biome.
  - Small decision (Claude): a new spot never appears where the last one just was, so a 3x3 pool cannot hold a permanent spot.
- **Q5. Allowed biomes, three families** (fewer, to keep it simple; rivers and swamps are out for now):
  - **Oceans:** warm, lukewarm, normal, cold, frozen, and their deep versions.
  - **Caves:** Lush Caves, Dripstone Caves, Deep Dark, Sulfur Caves.
  - **Nether:** lava.
  - One shared loot table, plus a few exclusive items per family.
- **Lava fishing** needs a lava rod, or a Rune that gives the same effect to another rod.
- **Fishing has its own Finds** (rare materials).
- **Fish have a size.** Bigger = better Rarity = rarer. No trophy to display.
- **Cooked fish give potion effects**, stronger with the Rarity of the fish.
- **Q6. Every Rune in the game can be fished up** (for now), whatever its Job. Exception to the Cache rule "Runes of another Job never drop" (`docs/rewards.md`). Rarity odds stay hard.
- **Q7. Fish:** the 4 vanilla fish + about 9 new ones, 3 per family. Each fish has one potion effect when cooked, so each family has its own reason to go there. The list is a small decision. Examples: tuna (Strength), flying fish (Jump Boost), a glowing cave fish (Night Vision), a magma fish (Fire Resistance).
- **Q8. Rod Blueprints are only fished up.** Fishing Levels never unlock anything; they only give Milestone Caches, like the other Jobs.
  - Every Rune rod, from Common to Legendary, needs its Blueprint. The first one is fished with the vanilla rod. (In the other Jobs only Legendary gear needs a Blueprint.)
  - A Blueprint the player already unlocked can never be fished again by that player.
  - Better rods need rare loot from fishing in their recipe.
- **Q9. Four rod lines**, stronger with Rarity:

| Line | Effect |
|---|---|
| Swift | Fish bite much faster |
| Lucky | Better Rarity odds on everything |
| Bountiful | Chance of 2 or 3 catches at once |
| Magma | Fishes in lava, with better odds there |

  Legendary rods combine lines: one for water, one that does everything in water and lava.
- **Q10. Fishing Runes** (fit: fishing rod):

| Rune | Effect | Rarity |
|---|---|---|
| Frequent Spots (working name) | Fishing Spots are more frequent around the player | Uncommon |
| Lasting Spots (working name) | Fishing Spots around the player stay longer | Uncommon |
| Lava Fishing (working name) | The rod can also fish in lava | Epic |
| Lure (vanilla name) | Fish bite faster | Common |
| Luck of the Sea (vanilla name) | Better Rarity odds | Rare |
| Chum (working name) | Active: creates a Fishing Spot where the player looks. **Very long cooldown**, so it cannot be abused | Epic |

  - Active Runes on a rod fire with **sneak + right-click**, like on a bow (right-click casts the line).
  - Not now: Multishot on a rod (several lines at once).

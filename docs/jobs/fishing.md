# Fishing: design (grilling with Alfred, 2026-12-21 / 22)

**Status: design done. Built: the textures (#944), the Fishing Spots (#917), Rune rods as a kind of Rune Tool (#921), the Fishing Job with its XP (#918) and the loot table (#919).** Build map: #916. Terms are in `../../CONTEXT.md`. Every number lives in config and is tuned by playtests. "Small decision" = picked by Claude, can be tuned.

## Idea
- **A support Job**: anyone can fish, and it feeds Runes to every other Job.
- **A peaceful Job**: a player can do nothing but fish. **No mob is ever fished up** (postponed, Alfred does not like it for now).
- **Catching must feel really good.** A full "dopamine" pass comes later for the whole plugin; keep it in mind here.

## How a catch works (Q1, Q2)
- **Vanilla fishing is the base:** cast, wait, bite, right-click. **No fight, no mini-game.** A rare catch is just a rare item.
- **Bite song:** a small rhythm of low notes ("dong") plays while the player can right-click to catch.
- **Loot song:** a simple ding for Common, then longer and more satisfying suites of notes as the Rarity goes up. Vanilla note sounds.

## Fishing Spots (Q3, Q4, Q5) *(built, #917: water only)*
- **A player can only fish in a Fishing Spot**, shown by particles. Outside one, nothing bites.
- Spots appear and disappear over time, so fishing cannot be automated with redstone.
- **Shared:** every player sees the same spots and can fish there together. Each player rolls their own loot.
- **Where:** at least 3x3 blocks of water (or lava), 2 blocks deep, in an allowed biome.
- Small decision: a new spot never appears where the last one just was, so a 3x3 pool cannot hold a permanent spot.
- **Allowed biomes, three families** (few on purpose; rivers and swamps are out for now):

| Family | Biomes | Liquid |
|---|---|---|
| Oceans | warm, lukewarm, normal, cold, frozen, and their deep versions | water |
| Caves | Lush Caves, Dripstone Caves, Deep Dark, Sulfur Caves | water |
| Nether | the Nether biomes | lava |

- One shared loot table everywhere, plus a few exclusive items per family (its fish and its Find).
- **Lava fishing** needs a Magma rod, or the Rune that gives the same effect to another rod.

How it works (small decisions; numbers in `config/fishing.yml`, code `gameplay.fishing`):
- A player with no spot within 32 blocks gets one, 3 to 14 blocks away. Players close to each other share it.
- It lives 60 to 120 s. The next one appears 10 s later.
- No new spot where one just was, for 3 min.
- A spot nobody is near disappears after 5 s (`fishing.spots.unseen-seconds`). It never loads a chunk.
- Water plants (kelp, seagrass) count as water. The surface needs air above it (no ice, no block).
- Outside a spot: no fish comes, no wake, no bite.
- If the spot disappears, a bite that already started can still be caught. A fish still swimming to the bobber turns back.
- Look: a ring of dust on the water, wakes and splashes. Aqua in oceans, green with glow in caves.
- Chum (not built) follows the size, depth and biome rules, but may bring a spot back where one just was.
- The Nether family comes with lava fishing (not built).

## Loot (Q6, Q12) *(built, #919, except Finds and rod Blueprints)*
Rough odds per catch (starting values):

| Loot | Odds | Inside |
|---|---|---|
| Fish | 70% | Vanilla and new fish, all sizes |
| Useful items | 13% | Nautilus shell, name tag, saddle, prismarine, amethyst, gold, diamonds, Repair Kit |
| Runes | 10% | Any Rune in the game |
| Junk | 4% | Old boot, stick, bone, string… |
| Fishing Finds | 2% | See "Finds" |
| Rod Blueprints | 1% | Only the ones the player has not unlocked |

- **Runes are fished directly, not inside a Rune Cache:** the catch is the gacha moment. This replaces the rule "a fished enchanted book becomes an Uncommon Rune Cache" (`overrides.BookLootListener`; chests and trades keep it).
- **Every Rune can be fished up (for now), whatever its Job.** Exception to the Cache rule "Runes of another Job never drop" (`../rewards.md`). Test Runes never.
- No Finds from other Jobs.
- When the player has every rod Blueprint, that 1% goes to the other loot (small decision).
- The old boot is a junk item, not wearable: vanilla armor is Locked Gear (small decision).

### How the roll works (built)
Code: `gameplay.fishing.FishingLoot` (the roll), `content.rewards.FishingLootContentModule` (the items).

1. The **kind** is rolled: the odds above (`fishing.loot.kinds` in `config/fishing.yml`). A kind with nothing to give (Finds, Blueprints for now) leaves its share to the others: fish 72%, useful 13%, Runes 10%, junk 4%.
2. **One entry of that kind** is rolled. Luck only acts here.

- **Luck:** an entry weighs `base weight × (1 + luck) ^ (its Rarity index)`, Common = 0 … Legendary = 4. So +50% luck multiplies a Legendary weight by 5, and never changes the share of a kind. Sources add up (`FishingLoot.addLuckBonus`); none is built yet.
- Every result has a Rarity. A catch fires `FishingCatchEvent` (the result and where the bobber was).
- The result is the item that flies out of the water. Vanilla XP orbs stay.

Entries (small decisions; fish use the vanilla odds until sizes are built):

| Kind | Entry (Rarity, base weight) |
|---|---|
| Fish | Cod (C, 60), Salmon (C, 25), Pufferfish (C, 13), Tropical Fish (C, 2) |
| Useful | 2-5 Prismarine Shards (C, 22), 2-4 Amethyst Shards (C, 18), Nautilus Shell (U, 16), Name Tag (U, 14), 1-3 Gold Ingots (U, 12), Saddle (U, 10), 1-2 Diamonds (R, 6), Repair Kit (R, 4) |
| Junk | Old Boot `old_boot` (C, 30), 1-3 Sticks (C, 25), 1-2 Bones (C, 20), 1-2 String (C, 20), Bowl (C, 5) |

**Rune Rarity** (`fishing.loot.rune-odds`), then one Rune of that Rarity, all equal. If there is none, one Rarity lower.

| Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|
| 70% | 22% | 6.5% | 1.3% | 0.2% |

## Fish (Q7, Q15)
- The 4 vanilla fish + 9 new ones, 3 per family.
- **Size sets the Rarity:** bigger = better Rarity = rarer. Small / Medium / Big / Huge / Giant = Common → Legendary. Nothing to display (no trophies).
- **Cooked fish give a potion effect. The kind of fish picks the effect, the Rarity picks its strength.** Raw fish give no effect.
- Fish of the same kind and Rarity stack, so the tooltip shows the size class, not centimetres.

| Rarity | Effect level | Duration |
|---|---|---|
| Common | I | 30 s |
| Uncommon | I | 1 min 30 |
| Rare | II | 2 min |
| Epic | II | 5 min |
| Legendary | III | 10 min |

Fish list (small decisions; names are working names):

| Fish | Where | Effect when cooked |
|---|---|---|
| Cod | Oceans, caves | Regeneration |
| Salmon | Oceans, caves | Speed |
| Tropical Fish | Oceans, caves | Water Breathing |
| Pufferfish | Oceans, caves | Resistance |
| Tuna | Oceans | Strength |
| Flying Fish | Oceans | Jump Boost |
| Sailfish | Oceans | Dolphin's Grace |
| Glowfin | Caves | Night Vision |
| Crystal Blindfish | Caves | Haste |
| Mosscarp | Caves | Absorption |
| Magma Fish | Nether | Fire Resistance |
| Ghostray | Nether | Slow Falling |
| Bone Pike | Nether | Health Boost |

- An effect with no useful level (Night Vision, Water Breathing, Fire Resistance, Slow Falling, Dolphin's Grace) only gets longer.
- Resistance and Regeneration may need lower levels or shorter times: to check in playtests.

## Finds (Q11)
| Find | Where | Used for |
|---|---|---|
| Black Pearl | Oceans | Swift and Lucky rods |
| Glowing Scale | Caves | Lucky and Bountiful rods |
| Ember Scale | Nether | Magma rods |
| Golden Hook | Anywhere, super rare | Every Legendary rod |

- **The first Magma rod never needs an Ember Scale** (you cannot fish in lava without it). It uses normal Nether materials (magma blocks, blaze rods).

## Rods (Q8, Q9)
- **A Rune rod is a kind of Rune Tool** *(built, #921)*: vanilla `FISHING_ROD` base (`ToolKind.FISHING_ROD`), with Rarity, Trait, Rune slots, Capacity and durability. It casts and catches like vanilla, and shows its "cast" look while the line is out.
  - Broken (0 durability): it can't cast, and keeps its Runes.
  - Only Runes with the `FISHING_ROD` Fit go in it.
  - The vanilla rod stays usable: the starting rod, no Capacity.
  - Durability follows the Harvest Tier of its Rarity, like other tools (small decision). The tooltip shows no Harvest Tier.
  - No Mastery yet: a catch in a Fishing Spot gives none.
  - Test rod: `test_fishing_rod` (hidden, Common, 2 slots, Capacity 12, 6 durability, look of the Reed Rod). `test_active_rune` fits it.
  - The rods below are not built yet.
- **Blueprints only come from fishing.** Fishing Levels never unlock anything; they only give Milestone Caches, like the other Jobs.
- **Every craftable Rune rod, Common to Legendary, needs its Blueprint.** The first one is fished with the vanilla rod, which stays usable. (In the other Jobs only Legendary gear needs a Blueprint.)
- **A Blueprint the player already unlocked can never be fished again by that player.**
- Better rods need Fishing Finds in their recipe.

| Line | Effect, stronger with Rarity |
|---|---|
| Swift | Fish bite much faster |
| Lucky | Better Rarity odds on everything |
| Bountiful | Chance of 2 or 3 catches at once |
| Magma | Fishes in lava, with better odds there |

- **Two Legendary rods** combine lines: one for water, one that does everything in water and lava.
- Small decision: each line has one rod per Rarity, Common to Epic, and each one is an Upgrade of the one before.

Rod ids and names (small decisions, working names):

| Line | Common | Uncommon | Rare | Epic |
|---|---|---|---|---|
| Swift | `reed_rod` Reed Rod | `minnow_rod` Minnow Rod | `kingfisher_rod` Kingfisher Rod | `stormreel_rod` Stormreel Rod |
| Lucky | `clover_rod` Clover Rod | `charm_rod` Charm Rod | `pearl_rod` Pearl Rod | `moonlit_rod` Moonlit Rod |
| Bountiful | `twin_rod` Twin Rod | `trawler_rod` Trawler Rod | `shoal_rod` Shoal Rod | `maelstrom_rod` Maelstrom Rod |
| Magma | `basalt_rod` Basalt Rod | `ember_rod` Ember Rod | `firebrand_rod` Firebrand Rod | `inferno_rod` Inferno Rod |

Legendary: `tidecaller` Tidecaller (water: Swift + Lucky + Bountiful) and `worldfisher` Worldfisher (all 4 lines, water and lava).

### Relic (Q13)
- **Leviathan**: fished up in any Fishing Spot, ultra rare, only from Fishing Level 25 (the usual Relic rule).
- On a catch, it has a chance to turn the spot into a **Golden Spot for 1 minute**: everyone fishing there gets much better odds.
- Animated texture and particles, like every Legendary Relic. No second Relic and no Fused Relic for now.

## Runes (Q10)
Fit: fishing rod.

| Rune | Effect | Rarity | Max Rank | Rank 1 → max (starting values) |
|---|---|---|---|---|
| Lure (vanilla name) | Fish bite faster | Common | 5 | wait time -10% → -50% (10% per Rank) |
| Frequent Spots (working name) | Fishing Spots are more frequent around the player | Uncommon | 5 | +20% → +100% (20% per Rank) |
| Lasting Spots (working name) | Fishing Spots around the player stay longer | Uncommon | 5 | +20% → +100% (20% per Rank) |
| Luck of the Sea (vanilla name) | Better Rarity odds | Rare | 5 | +10% luck → +50% (10% per Rank) |
| Lava Fishing (working name) | The rod can also fish in lava | Epic | 1 | on or off |
| Chum (working name) | Active: creates a Fishing Spot where the player looks. **Very long cooldown**, so it cannot be abused | Epic | 4 | cooldown 10 / 8 / 6 / 5 min |

- Max Ranks approved by Alfred (2026-12-22). Lure and Chum need a limit: no instant bites, no non-stop Fishing Spots.

- Active Runes on a rod fire with **sneak + right-click**, like on a bow (right-click casts the line). *(built, #921)* Like on a bow, the vanilla use is not cancelled: sneak + right-click also casts or reels.
- Chum follows the same rules as any spot: 3x3, 2 deep, allowed biome (small decision).
- Not now: Multishot on a rod (several lines at once).

## Quests (Q14)
Base sizes are for the Common Tier; the Tier multiplies them.

| Quest | Base |
|---|---|
| Catch | 10 fish |
| Place | 10 catches in one family (oceans, caves or Nether) |
| Size | 3 fish, Rare or bigger |
| Variety | 4 different kinds of fish |
| Treasure | 2 Runes fished up |

- A Nether Place Quest is only given to a player who can already fish in lava.

## Job XP *(built, #918)*
- Small decision: every catch in a Fishing Spot gives Fishing XP, more for a better Rarity. Junk gives a little.
- Small decision: a catch never also rolls a Rune Cache drop, because Runes are already fished directly. Milestone Caches stay.
- Small decision: Account Rate **1.0**, like Mining (the player does nothing else while fishing).
- Starting XP (`fishing.xp` in `config/fishing.yml`):

| Catch | Junk | Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|---|---|
| XP | 2 | 8 | 14 | 24 | 40 | 70 |

- The Rarity is the item's Rune Rarity. A vanilla item is Common, even when the loot table gives it a higher one.
- Junk = the vanilla items of `fishing.junk-items` (unless enchanted) and the plugin items of `fishing.junk-ids` (the old boot).
- No XP in Creative.
- The spot is remembered at the bite: a catch still counts if the spot is gone when the player reels in.
- A catch fires a `JobActionEvent` (`caught()`: item, Rarity, junk, spot family) for Quests (`gameplay.fishing.CatchXpListener`).
- Fishing Levels unlock nothing but Milestone Caches.

## Textures *(built, #944)*
Ids, generators and wiring: `../art-direction.md`, "Fishing".
- 9 new fish, raw and cooked, and cooked versions of the tropical fish and pufferfish. *(built)*
- 4 Finds, the old boot. *(built)*
- 16 line rods, 2 Legendary rods, Leviathan (animated), each with its "cast" look. *(built)*
- Logos of the 6 Runes, Fishing Job icon, Blueprint drawings of the 18 craftable rods. *(built)*
- The old boot and the Job (with its icon) are in the game. The other items and the Runes that use these textures are not built yet.

## Later
- Mobs in the water, Multishot on a rod, more biomes (rivers, swamps), the dopamine pass.

# Rewards: loot tables

Decided 2026-11-15 (issue #41). Builds on ADR 0002 and `design-decisions.md` ("Every Cache rolls the same loot table").

## Architecture
`gameplay.rewards` is a small engine. **It knows no reward kind**, so there is no cycle: Jobs (milestone Caches) and Quests (rewards) use Rewards, and Rewards imports neither.

- `RewardsModule` provides an empty `LootTableRegistry` and a `LootRoller`, and adds `/rune loot`.
- `Reward`: `available(RollContext)` and `roll(RollContext, RandomGenerator)` → `Drop`.
- `Drop`: `describe()` (a `Component`) and `give(Player)`.
- `LootTable`: Java builder, a list of entries `(Reward, base weight, Rarity of the entry)`.
- `RollContext`: player UUID, the source Rarity (Cache Rarity or Quest Tier) and an optional Job **id** (an id, so Rewards does not import Jobs).
- **Rolling is pure.** It returns a `List<Drop>` and gives nothing. The caller decides when to call `give` (the Cache reel). **A completed Quest no longer rolls (1.1, D40):** `QuestTracker` gives a Cache item of the Quest Tier (`Caches.create`), and the roll happens when the player opens it. The `RandomGenerator` is passed in, so tests use a seed.
- Each reward kind lives in the module that owns the thing:

| Reward | Package | Notes |
|---|---|---|
| `RuneReward` | `gameplay.runes` | One Rune (Rank 1) of the entry's Rarity |
| `ItemReward` | `gameplay.items` | An item id, min to max count |
| `JobXpReward` | `gameplay.jobs` | Needs a Job in the context, else not available |
| `AccountXpReward` | `gameplay.jobs` | Uses `JobProgress.addAccountXpBonus` (no Job XP behind it) |
| `RerollTokenReward` | `gameplay.quests` | Uses `RerollTokens.grant`, capped at the max held |

- Blueprint loot reward (`BlueprintReward`): one Blueprint from a pool the player has not used, with the Rarity of the item it unlocks. Not available when the player used them all. Used by the fishing loot (`jobs/fishing/rod-blueprints.md`).
- Tables are filled by a Content module: `content.rewards.CoreLootModule`.

## How a Rarity shifts the odds
Weight of an entry = `base weight × boost ^ (entry Rarity index)`. Common = 0 … Legendary = 4.

- `boost` comes from the source Rarity: config `rewards.rarity-boost` = **1 / 1.5 / 2 / 3 / 4** (Common → Legendary).
- `RollContext.luck` (0 by default) multiplies the boost by `1 + luck`. Only fishing uses it (`jobs/fishing.md`, "Loot").
- An entry whose reward is not available has weight 0.

With Rune base weights 1000 / 400 / 150 / 40 / 5, the Rune Rarity odds (%) are:

| Source | C | U | R | E | L |
|---|---|---|---|---|---|
| Common | 63 | 25 | 9 | 3 | 0.3 |
| Uncommon | 48 | 29 | 16 | 6 | 1 |
| Rare | 36 | 29 | 21 | 11 | 3 |
| Epic | 20 | 24 | 27 | 21 | 8 |
| Legendary | 11 | 18 | 27 | 29 | 14 |

`LootRollerTest` checks this table (seeded, ±1%).

## Quantity
Number of rolls per open: config `rewards.rolls-by-rarity` = **1 / 1 / 2 / 2 / 3**. Three rolls at 29% Epic is how a Legendary Cache gives several Epic Runes.

## Job bias (60 / 40)
- A Rune belongs to a Job when its definition names it (`Rune.job()`) or when config `rune-drops.jobs` lists it (`config/rune_drops.yml`, several Jobs allowed: Damage is Combat and Archery). In neither = a general Rune. The lists are in config because they are balancing: no Rune file changes.
- **Weapon and tool Runes belong to their Job** (Alfred, 2026-12-23), so a Combat Cache never gives Plow. Runes for many kinds of items (Efficiency, Fortune, Mending, armor Runes) stay general.
- **Runes wanted on every item drop 3 times more often** than the others of their Rarity: Mending, Renewal, Unbreaking, Magnet, Protection (config `rune-drops.weights`, also for fished Runes).
- `RuneReward` with a Job in the context picks that Job's Runes with chance config `rewards.job-bias` = **0.6**, otherwise general Runes. A Cache with no Job (from an enchanted book) picks among every Rune whose definition names no Job, listed in config or not. Otherwise Runes of another Job never drop. (Fishing is the exception: any Rune can be fished up directly, `RuneReward.anyJob`, see `jobs/fishing.md`.)
- If the chosen pool has no Rune of that Rarity, it uses the other pool. If both are empty, it takes a Rune config links to another Job (Fishing has no Rune of its own and there is no general Legendary Rune, so this is how a Legendary Fishing Milestone Cache gives one; Combat and Archery have Runes of every Rarity, so it never happens to them). If there is none either, it steps down one Rarity and tries again. If it finds nothing at all, the entry is not available.

## First table: `cache`

| Entry | Base weight | Entry Rarity |
|---|---|---|
| Rune, Common | 1000 | Common |
| Rune, Uncommon | 400 | Uncommon |
| Rune, Rare | 150 | Rare |
| Rune, Epic | 40 | Epic |
| Rune, Legendary | 5 | Legendary |
| Job XP 100 | 150 | Common |
| Account XP 100 | 100 | Common |
| Reroll Token ×1 | 60 | Uncommon |
| Repair Kit ×1 | 80 | Uncommon |

- Base weights and amounts live in Java (content). Only the 3 tuning numbers go in `config.yml`.
- Rare ingredients come later, with the tickets that define them. Test Runes (`test_rune`, `test_active_rune`, any id starting with `test_`) never come from loot (`Rune#isTest()`), so until a real Rune exists a Rune entry gives nothing. Test Runes stay available through `/rune debug install` and `/rune give`.

## Command
`/rune loot roll <table> [rarity] [job]`: prints each Drop and **gives** them to the sender. Default Rarity: Common. Default Job: none. An unknown Job id gives no Job-bound result (Rewards cannot check Job ids).

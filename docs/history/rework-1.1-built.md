# Rune 1.1 rework: built decisions (archive)

Moved out of the 1.1 rework file (now `docs/history/rework-1.1.md`) once built. **Agents: do not read this file** unless a doc points to one of these D-numbers.

### D3. Places stay, biome Runes go (Q3, 2026-12-12) ***(built)***
- **Deleted:** Affinity Runes (every variant, on every tool, hoe Affinity included) and Sanctuary Runes.
- **Kept:** the Place system, **Place Quests**, `/rune where`, and **Finds that drop only in some biomes** (Seashell, Truffle, Amber, Frost Crystal, Fulgurite…).
- So "remove everything biome-based" means: no gear and no Rune is ever stronger because of the biome you stand in. Biomes can still decide where things drop and what a Quest asks for.
- **Exception: Grovewarden stays as it is** (Alfred, 2026-12-12: "I like this forest bonus"). The Fused Relic keeps its `forest_guard` Trait: Regeneration II + Resistance I while held in a forest Place. It is the only gear that may be stronger because of the biome.

### D4. Specialist Runes are deleted (item 21, 2026-12-12) ***(built)***
- Every Specialist variant goes: `<ore>`, `<wood>`, `<crop>`. They add no interesting gameplay.
- Haste stays (now Efficiency, D17) as the general speed Rune.

### D5. Recharge is a Player Rune (Q4, 2026-12-12) ***(built)***
- Recharge fits **`PLAYER` only**. It no longer fits any tool.
- It cuts the cooldown of **every** Active Rune on every tool, and of every click Trait (Fang Line, Fang Wave, Ore Pull, later ones).
- Numbers unchanged: −8% per Rank, Max Rank 5, total clamped to 60%. Still applied when a cooldown starts.

### D6. The 4 Job armor sets are deleted (Q5, 2026-12-12) ***(built)***
- **Deleted:** every current Rune Armor piece (Mining, Woodcutting, Excavation, Farming sets) and their charge mechanics: depth scaling, **Rhythm**, **Trove**, **Bounty** (and their action-bar charges and Scales).
- Why: "cool ideas but underwhelming."
- 🔜 Parked idea: a charge mechanic could come back later as a Rune. Not in 1.1 unless decided.
- New armor = the rarity lines of item 2 (designed below).

### D11. Only Excavation Finds give bonus XP (Q9, 2026-12-12) ***(built)***
- An **Excavation** Find gives bonus Excavation XP (amount by its Rarity: small decision). Area effects still roll Finds at ×0.25.
- Finds of every other Job give **no** extra XP: only the item.
- A Find never gives a Cache roll.
- (2026-12-13) The Excavation bonus XP is now **on** in `config/finds.yml` (`bonus-xp: true`); other Jobs stay off.

### D12. Farming Finds = golden seeds (Q10, 2026-12-12) ***(built)***
- For now, **each seed crop** has one Find: a **golden seed** that cannot be planted (wheat, beetroot, pumpkin, melon, torchflower, pitcher). It is a rare crafting ingredient.
- Other crops (carrot, potato, berries…) get their Find later.
- **Really rare: about 1/1000 per Harvest or rarer** (exact chances = small decision, tune in config).
- Mirrors Woodcutting's Golden Sapling.

### D13. Woodcutting Finds: Golden Log and Golden Sapling (Q11, 2026-12-12) ***(built)***
- **Golden Log**: rolls once per **Felled Tree** (placed logs never count, so it can't be farmed).
- **Golden Sapling**: in the **leaves' drop table**, so it can drop when leaves are broken or decay. Bone-meal-grown leaves roll at ×0.25 (same rule as everything grown by bone meal).
- Both are crafting ingredients only: neither can be placed or planted.
- **Really rare for both** (about 1/1000 or rarer; exact chances = small decision).

### D14. Tungsten becomes a real ore (Q12, 2026-12-12) ***(built)***
- **Built:** raw tungsten, ingot, block, smelting, the ore drop, and world generation (deepslate, Y −64 to −41, 2–4 blocks, 0.04 veins per chunk).
- The texture is **deepslate** (deepslate iron ore with steel-blue spots), so tungsten **generates below Y −40 only, really really rare** (exact vein size and count = small decision).
- One ore only (the existing deepslate one, note 20). No stone version.
- Chain: ore → **raw tungsten** (drop) → smelt → **tungsten ingot** → 9 ingots = **tungsten block**.
- The **block is an item only, not placeable for now** (no new Custom Block slot used: 4 of 5 stay free).
- Used in the high Rarities of the **Bulwark** line (tank) and the Epic **Storm** line (damage, Mining material, D8 and D9; decided).
- Replaces "test ore, no world generation" in `docs/jobs/mining.md` (Tungsten ore).

### D16. Resistance Runes move to armor (Q14, 2026-12-12) ***(built)***
- The 4 Resistances (Fire, Blast, Projectile, Fall) become **Armor Runes**: no longer `PLAYER`.
- Fire, Blast, Projectile fit **every armor piece**. Fall (Feather Falling) fits **boots only**, like vanilla.
- Stacking across pieces, still clamped to 80% per damage type.
- Player Runes keep the body effects (Vitality, Aegis, Swiftness, Double Jump, Growth, Shrink, Recharge).

### D17. Vanilla names for vanilla effects (Q15, 2026-12-12) ***(built)***
- **A Rune that copies a vanilla enchantment has exactly the vanilla name** (EN and the vanilla FR name). No "Rune of …", no invented synonym. Ids follow (no players yet, D2).
- Renames: Sturdy → **Unbreaking**; Haste → **Efficiency**; Resistance: Fire / Blast / Projectile → **Fire / Blast / Projectile Protection**; Resistance: Fall → **Feather Falling**; "Rune of Fortune" → **Fortune**; "Rune of Silk Touch" → **Silk Touch**. Mending is already right.
- Runes with no vanilla equivalent keep their own names (Smelt, Magnet, Veinminer…).
- Same rule for every future Rune (weapon enchantments with Combat / Archery…).

### D19. Zap Rune (Q16, 2026-12-12) ***(built)***
- **Built:** Max Rank 4, damage = Rank x 2 (one heart per Rank), range 8, nearest hostile mob (Enemy, or any mob targeting the player). 4 Heartbeat subscriptions, phases 0 / 5 / 10 / 15 (head, chest, legs, feet). Look: zap preset (spark arc + crackle). Logo comes with the design ticket.
- **Decided:** FR name is **Éclair** (EN: Zap).
- **Decided:** zaps ignore walls (no line-of-sight check).
- Armor Rune, **Rare**, fits **every armor piece**. Rank raises the damage.
- Each second, a zap hits **one hostile mob** (or a mob attacking the player) within **8 blocks**. Never players, never passive animals.
- **Exception to Stacking:** Zap on several pieces does **not** add up. **Each piece fires its own zap with its own Rank**, offset in time: 4 pieces = a zap every 0.25 s (e.g. three Rank 4 and one Rank 1 = three strong zaps, one weak).
- Particle animation for the zap (an arc from the player to the target): small decision, but must look good (item 18).

### D20. Boomerang on axe, pickaxe and shovel (Q17, 2026-12-12) ***(built)***
- Boomerang fits **axe, pickaxe and shovel** (still Epic, Active, no cooldown).
- It breaks the **first block it hits** if the tool can harvest it (Harvest Tier) and the block is natural. A placed block, or a block the tool cannot harvest, stops it: nothing breaks. The axe keeps flying through leaves.
- **Range for all 3 tools:** Rank 1 = 5, 2 = 6, 3 = 8, 4 = 10, then **+2 per Rank, no Max Rank**.
- 🔜 Later, with Archery: Multishot also throws extra tools at the blocks around the target. Rule for future Runes: look for combos like this.

### D21. Replant takes saplings from the inventory (item 9, 2026-12-12) ***(built)***
- Built: shared `Replanter` (`gameplay.planting`), used by `ReplantListener` (trees) and `CropReplantListener` (crops). Both have tests.
- Fact: Replant is already **one Rune** for axe and hoe, and crops already use one seed from the inventory (none = no replant).
- Change: **trees too** now use one matching sapling (propagule, fungus) **from the inventory**; none in the inventory = no replant. Always the right one for the wood type.
- Motherroot (`regrow`) is a Relic Trait, unchanged.

### D24. Worm Form and the God Emperor of Sand (Q20, 2026-12-12) ***(built)***
- The worm Rune is named **Worm Form** (FR: Forme de ver). Not "Excavator" (an Epic shovel already has that name) nor "Sandworm" (taken).
- Shovel, **Epic**, Active, **Max Rank 4**: the player becomes **1 block tall**, moves **×2 faster** (multiplies with Player speed Runes such as Swiftness) and gets **auto-step** like a horse. Works anywhere.
- Duration: Rank 1 = 5 s, 2 = 10 s, 3 = 15 s, **Rank 4 = infinite (toggle on/off)**. Cooldown **30 s, starting when the effect ends**.
- **God Emperor of Sand** (FR: Dieu-Empereur des sables, a Dune reference): a **shovel Relic** with Worm Form at max (toggle) built in as its Trait. Other stats: small decisions.

### D25. Worm Form: invisible travel mode (Q21, 2026-12-12) ***(built)***
- While in Worm Form the player is **invisible** (tool and armor hidden too, also in the player's own view: the shared `ToolHider` gives the held tool the empty model `rune:hidden` while the Rune is active, see "Runes" in `docs/design-decisions.md`) and **becomes a worm**: a few brown block display segments (the head is exactly on the player, the body follows their path) like a sandworm from Dune, with dirt particles on its body. Nothing is placed in the world; the worm is not saved.
- Moving costs the same hunger per second as walking (movement exhaustion × 0.5 at ×2 speed).
- **No attacking and no mining** while in Worm Form: it is a travel and escape mode only.

### D26. Plow Rune (Q22, 2026-12-12) ***(built)***
- **Plow** (FR: Labour): hoe, **Uncommon**, Active, **Max Rank 4**. Right-click tills every dirt / grass block (what a hoe can till) in a square around the targeted block, **same height only**.
- Area: 3×3 → 5×5 → 7×7 → 9×9. **Cooldown fixed and short (~3 s)**, it does not grow with Rank.
- Follows "sneaking = plain tool" (no fire while sneaking).

### D27. Light Step and Capacity Cost overrides (Q23, 2026-12-12) ***(built)***
- **Light Step** (FR: Pas léger): boots Armor Rune, **Epic**, Max Rank 1. Jumping or landing on farmland never tramples it.
- **Capacity Cost override:** a Rune can set its own Capacity Cost instead of "Rarity base + 1 per Rank". Light Step costs **1**. Use it only for pure utility Runes that are not strong (Alfred: "just really useful for a farmer").

### D29. Health bar Rune (Q25, 2026-12-12) ***(built: Life Sight)***
- Player Rune, **Uncommon**. Shows a small health line (e.g. `❤ 14`) above **hostile mobs and players** only (no animals or villagers).
- **Only the wearer sees it** (per-player display, not the vanilla scoreboard).
- **Rank = range:** 8 / 16 / 24 / 32 blocks, Max Rank 4. Name: small decision.

### D45. Effects are named values (audit Q3, 2026-12-12) ***(built)***
- **Passive Runes and Traits are named values** (effect id + value per Rank) read by the system that needs them (drops, speed, protection…).
- **Trigger / Condition stay only for Active Runes.** No more empty Effects registered as a name.
- ADR 0002 is amended to say this (when the Rune builder, audit F11, is built).

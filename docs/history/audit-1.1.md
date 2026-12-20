> **Archived 2026-12-20: the 1.1 audit is done** (map "1.1 – Foundations" closed). Agents: do not read this file unless a doc points to an F-number. The services it asked for are in `docs/architecture.md`.

# Rune 1.1 audit (D42 step 2)

**Status: report only. No code was changed.** Written 2026-12-12 on `main` at `59dc0ea`.
Read with `docs/rework-1.1.md` (it wins). D-numbers point there.

Scope: `src/main/java` (413 files, 33k lines), `src/test` (153 files), `src/main/resources`, `wiki/`, `docs/`.

## Top 10 changes (most 1.1 features unblocked first)

1. **One Rune builder (`RuneSpec`)**: ~25 new Runes in 1.1 stop copying 5 different helpers. → F11
2. **One "active effects" snapshot per player** (player, each armor piece, held tool), cached. Recharge, armor Runes, Zap, Allay, Light Step, lag. → F4
3. **Block origin on every break** (natural / placed / fluid / bone meal), read once. Fixes the D39 bug path. → F2
4. **One drop pipeline** (change → multiply → route) instead of 10 listeners fighting at `HIGHEST`. → F3
5. **`BlockBreaker` service** (today's `MultiBreak`, built 20 times): one instance, harvest check, Allay cause, no-durability option. → F6
6. **Block Tracking cache in memory**: today every check reads and scans a chunk array. Biggest lag risk for big fields. → F8
7. **One cooldown service**: 6 copies today, one ignores Recharge. → F5
8. **One heartbeat task** with per-player phases: Zap offsets, Allay ticks, health bars; replaces ~15 timers. → F9
9. **Private displays in Foundations** (seen by one player): health bars, Worm Form trail, Prospector, Block Reveal. → F10
10. **Find engine v2** (sources: block, Felled Tree, leaves incl. decay, Harvest; per-Job XP rule). → F14

---

## 0. Removals check (map "1.1 – Removals")

- **All 7 child tickets are closed** (#533–#539). **The map issue #532 is still open**: close it.
- Code, config, lang, textures, wiki data: **clean**. No Worldpick, Yggdrasil, Affinity, Sanctuary, Specialist, Rhythm, Trove, Bounty, Sturdy, Haste, "Resistance:" left. Every pack file is listed in `files.txt`, no unused texture, EN and FR lang have the same 581 keys.
- `poplar` hits are the real 26.1 wood, not a biome axe. OK.
- I could not run `./gradlew test` here (Gradle download blocked by the network). CI is the check.

Leftovers found (all docs or test fixtures):

| Where | What | Fix |
|---|---|---|
| `CONTEXT.md`, Farming | "Affinity on a hoe gives +1 drop chance" | Delete the sentence |
| `docs/art-direction.md:152` | "Affinity sockets: Beach, Desert…" | Delete |
| `docs/jobs/agility.md:21-24`, `CONTEXT.md` Agility | "Agility has a Rune Armor set" + "Élan" charge | Contradicts D6/D7 (no Job armor, no charge). Rewrite when Agility is designed |
| `src/test/.../TraitTest.java:74`, `RuneToolTest.java:101` | Trait id `"fiery"` as a test fixture | Rename to `test_trait` (cosmetic) |

---

## Findings (ranked by value)

Each finding: **what · where · why · proposal · effort · unblocks**.

### F11. Rune registration is copied in 5+ places ***(done: `RuneSpec`, every Rune incl. Active Runes)***
- **What:** each content module has its own "read `runes.<id>` base / per-rank / max-rank, register an empty Effect, build a `Rune`" helper.
- **Where:** `CoreRunesModule.configuredRune`, `WoodcuttingRunesModule.configured`, `RepairRunesModule.register`, `CorePlayerRunesModule.register`, `OreRunesModule.registerVeinminer`, plus each Active Rune module (`DigDashModule`, `GreatDigModule`, `BoomerangModule`…).
- **Why:** 1.1 adds ~25 Runes (11 armor enchantments, Zap, Plow, Light Step, Worm Form, Ender chest, Health bar, 9 Allay Runes). Each copy drifts (some check `max-rank`, some don't).
- **Proposal:** one builder in `gameplay.runes`: `RuneSpec.configured(ctx, id).rarity(…).fits(…).active(cooldownKey).describe(keys…).capacityCost(n).look(ALLAY)`. It also carries:
  - the **Capacity Cost override** (D27): `RuneRegistry.capacityCost` is already the only funnel, so this is small;
  - the **Allay look** (D36).
- **Effort:** M. **Unblocks:** D5, D16, D18, D19, D20, D24, D26, D27, D28, D29, D35, D36.

### F4. No shared "what is active on this player" snapshot
- **Done** (#581, #601, #602): `ActiveEffects` snapshot; gameplay, content and visuals read Rune values through it.
- **What:** every listener calls `loadout.sources(tool, player)` on every event. That clones the item meta and parses a string. `PlayerEffects` merges player + armor, but loses which piece a source came from.
- **Where:** 66 `Stacking.total` calls in 47 files; `PlayerEffects`, `ToolLoadout.sources`, `HeldTraits` and `AttributeRunes` (polling every 2 ticks).
- **Why:**
  - Zap needs **per piece** values (D19). Recharge needs **player + tool** (D5). Allay needs "is any Allay Rune active now" (D36). Light Step, Ender chest, Health bar read Player/armor Runes.
  - Lag: a 1,000-block Harvest Moon does ~15 meta clones per block.
- **Proposal:** `ActiveEffects` service (Gameplay): per player, sources of player Runes, each armor slot, main hand. Cached by item loadout string. Rebuilt on held-slot change, armor change, loadout change (F18), join. Fires `ActiveEffectsChangedEvent`. API: `total(player, id)`, `perPiece(player, id)`, `tool(player)`. Migrate callers step by step, not all at once.
- **Effort:** M. **Unblocks:** D5, D16, D18, D19, D24, D27, D28, D29, D36; lag.

### F2. The "placed" check is re-written in 9 listeners, with a nested-break bug
- **Done** (#578): `BlockOrigin` on every break, one `mayMultiply()` rule.
- **What:** drop listeners save `placedBreak` in a field at `BlockBreakEvent HIGH`, then read it in `BlockDropItemEvent`. Rules differ per listener.
- **Where:** `DropEffectsListener`, `TripleOresListener`, `TripleLogsListener`, `BonusGemsListener`, `BountifulGourdsListener`, `DoubleHarvestListener`, `CustomDropsListener`; plus `FindDropListener`, `NuggetDropListener`, `DowserShovelListener` with their own checks. `BlockXpRules` has the real rule.
- **Why (bugs to confirm with a test):**
  - **Likely cause of D39.** `RuneBlockBreakEvent` fires at `MONITOR`; area effects (`TunnelerListener`, `SphereDigListener`, `BlastListener`, `TunnelListener`) break more blocks *inside* it. Each inner break overwrites `placedBreak` and resets it to `null`. So the **outer placed block** then gets Fortune / Smelt / Triple. None of those 4 listeners checks if the origin was placed.
  - **Rules disagree:** `DropEffectsListener` skips bone-meal crops; `DoubleHarvestListener` multiplies them.
  - **Finds never drop from crops:** planting tags crops `placed`, and `FindDropListener` skips `placed`. Golden seeds (D12) cannot work today. It also ignores bone meal (D13 needs ×0.25).
- **Proposal:** Foundations: `RuneBlockBreakEvent` carries a `BlockOrigin` snapshot (tags read once, before Block Tracking clears them; two-block plants read their lower half). One rule in `BlockXpRules`: `origin.mayMultiply()` = XP factor is exactly 1 (natural, or a crop that grew naturally). Every drop multiplier, Find and Cache reads it. The `placedBreak` fields go away.
- **Tests:** placed stone + Tunneler → no Smelt on the origin; bone-meal wheat → no Double Harvest; natural wheat → Find can roll.
- **Effort:** S. **Unblocks:** D39, D12, D13, D37 (Allay breaks follow the same rule).

### F3. Drop changes have no order, only event priorities
- **Done** (#586): one `DropPipeline` with fixed stages.
- **What:** 10 listeners edit the same `BlockDropItemEvent`. 7 of them are at `HIGHEST`. Their order is the module load order (dependency order, then class name). Javadoc says "runs before Magnet": nothing enforces it.
- **Where:** `gameplay.drops.*`, `OrePull`, `SandwormListener`, `CustomDropsListener`. Three copies of "put drops in the inventory" (`MagnetListener.pull` reused by `OrePull` and `Sandworm` through their own `HIGHEST` handlers).
- **Why:** D37 (Allay breaks use the tool's Fortune / Smelt), D35 Collector (drops near the Allay go to you), Harvester. Every new drop effect adds another `HIGHEST` race.
- **Proposal:** `DropPipeline` service with fixed stages: **Replace** (Silk Touch, Smelt, Fortune) → **Multiply** (Triple Ores / Logs, gems, gourds, Double Harvest) → **Route** (Ender, Magnet, Ore Pull, Sandworm, Collector). Modules register a step in a stage (ADR 0004 style). One Bukkit listener. Steps get `BlockOrigin` and the tool's sources from F4.
- **Effort:** M. **Unblocks:** D35, D37, D39.

### F6. `MultiBreak` is fine, but built 20 times and missing options
- **Done** (#585, #605): `BlockBreaker` service, one usable-tool check and one area-effect guard.
- **What:** `new MultiBreak(ctx.get(Triggers.class))` in ~20 modules. Each caller repeats the guard `cause() != TOOL || isSingleBlock(...) || items.of(...).isEmpty()` (11×) and `items.of(t).isPresent() && !isBroken.test(t)` (16×). `isBroken` is threaded through every constructor.
- **Where:** `gameplay.veins.MultiBreak` and all its callers. `BoomerangModule` calls `player.breakBlock` directly.
- **Why:**
  - Boomerang (D20) and Allay (D37) must **never break a block the tool can't harvest**: there is no shared Harvest check (`HarvestTier` is only used for Custom Blocks).
  - Allay breaks: **no durability**, cause `ALLAY` (Finds ×0.25), maybe a tool that is not in the hand.
- **Proposal:** `BlockBreaker` service (`ctx.provide`, one instance). Options: cause (`TOOL`, `EFFECT`, `ALLAY`), `noDurability`, `harvestCheck`. A `UsableTool` predicate built in. A tiny base class or helper for "area effect started by the player's own break" so the guard is written once.
- **Effort:** M. **Unblocks:** D20, D35, D37.

### F8. Block Tracking reads the chunk PDC on every check (lag)
- **What:** `PdcBlockTracker.has` reads a `long[]` from the chunk PDC (a copy) and scans it. `tags()` does it for every tag. `add` copies the whole array and writes it back.
- **Where:** `foundations.blocktracking.PdcBlockTracker`. Called by XP, drops, Finds, `VeinScan`, `TreeScan`, area scans, Fang Wave (per log)…
- **Why:** **players build big fields.** A chunk with 20,000 placed blocks: each check scans 20,000 longs, several times per break. Placing blocks becomes O(n²) per chunk. Area effects multiply this.
- **Proposal:** keep the PDC format (no save change). Add an in-memory `Long` set per chunk and tag, loaded on chunk load, written on chunk unload / save and plugin stop (dirty flag). Same `BlockTracker` interface.
- **Tests:** same answers as today; a perf test with 50,000 entries.
- **Effort:** M. **Unblocks:** lag for every 1.1 area feature (D26, D35, D37).

### F5. Cooldowns are written 6 times (DONE: `CooldownService` exists; all 6 migrated; `startAfter` comes with Worm Form)
- **What:** `ActiveRunes` + 5 click Traits each keep `Map<UUID, Long> readyAt` and send their own "is recharging" action bar.
- **Where:** `FangLineListener`, `FangWaveListener`, `SandwormListener`, `HarvestMoonListener`, `OrePull`, `ActiveRunes`.
- **Why:**
  - **Bug:** `SandwormListener` never applies Recharge (no `Cooldowns.reduced`). D5 says every click Trait.
  - D5 moves Recharge to the player: today `Cooldowns.reduced` reads the **tool** only, so all 6 sites must change.
  - D24 Worm Form: cooldown starts **when the effect ends**. D26 Plow: fixed short cooldown.
- **Proposal:** one `CooldownService` (player, key): `start(seconds)` applies Recharge from F4, `startAfter(effectEnd)`, `remaining()`. The action bar moves to Feedback (Visuals listens to an event).
- **Effort:** S. **Unblocks:** D5, D24, D26.

### F9. ~15 separate repeating tasks (DONE: every per-player timer runs on `Heartbeat`; `Boomerang`, the `BlockBreaker` queue and `CustomBlockVisuals` are not per player and keep their own task)
- **What:** `HeldTraits` (2 ticks), `PlayerRunes` ×3 (2 ticks), `Durability` ×2, `RepairRunes`, `Detection` sonar, `ForestGuard`, `GazeFreeze`, `LeafRepair`, `BrushXp`, `Dowser`, `VerdantHeart`, `RelicParticles`, `CustomBlockVisuals`. Each loops online players and reads their items.
- **Why:** Zap needs **phase offsets** (4 pieces = one zap every 5 ticks, D19). Allay acts every 5 s (D35). Health bars update (D29). Gardener (D35).
- **Proposal:** `Heartbeat` service: `every(ticks, phase, (player, effects) -> …)`, one Bukkit task, reads the F4 snapshot. Zap = 4 subscriptions with phases 0/5/10/15. Migrate old timers when touched.
- **Effort:** S–M. **Unblocks:** D19, D29, D35, D36.
- **Small decisions (built):**
  - Dowser: the shared `seconds` counter is `server tick / 20`.
  - Brush XP: checked per player (only that player's pending blocks). A quitting player is checked once, then forgotten. A brush that finishes as the player quits still counts for Cache and Quests (the player is still online, so `JobActionEvent` fires). Before, only Job XP was paid.
  - Gaze Freeze: freezes are tracked per player. A mob moves again when nobody looks at it. A quitting player releases theirs.

### F10. Per-player displays live in Visuals, but 1.1 gameplay needs them
- **Done** (#577): `PrivateDisplays` lives in Foundations.
- **What:** `visuals.reveal.BlockReveal` already spawns hidden `BlockDisplay`s shown to one player, with cleanup. It is a Visuals service.
- **Why:** ADR 0003: nothing depends on Visuals. Prospector (Allay outlines ores, D35), Worm Form fake trail (D25), Health bars only the wearer sees (D29) are gameplay. `CustomBlockListener` also sends fake blocks itself.
- **Proposal:** `foundations.displays.PrivateDisplays`: block display, text display (riding a mob for health bars: no per-tick move), fake block (`sendBlockChange`). Cleanup on quit, chunk unload, plugin stop. `BlockReveal` sits on top.
- **Effort:** M. **Unblocks:** D25, D29, D35.

### F14. Find engine: block-only, one rule set
- **Done** (#589): Find engine v2 (sources, per-Job rules).
- **What:** `FindDropListener` rolls only on `RuneBlockBreakEvent`, with fixed sound and particle inline.
- **Why (D10–D13):**
  - Golden Log rolls **once per Felled Tree**: needs the `TreeFelled` event as a source.
  - Golden Sapling is in the **leaves' drop table**, also on **decay**: no `LeavesDecayEvent` handling anywhere.
  - Golden seeds: **mature Harvest** only, crop rule (see F2).
  - Only Excavation Finds give bonus XP (D11), by Rarity.
- **Proposal:** `FindDef` gets a `source` (BLOCK, FELLED_TREE, LEAVES, HARVEST) and a `job`. Per-Job settings in config (XP bonus on/off). Reuses `BlockOrigin` (F2). Feedback through the FX event (F15).
- **Effort:** M. **Unblocks:** D10, D11, D12, D13 (and D9 materials for D7/D15).

### F13. Attribute modifiers set by hand in 6 places
- **Done** (#579): `AttributeLayers` helper.
- **What:** each feature has its own `set(AttributeInstance…)` helper.
- **Where:** `AttributeRunes`, `HeldTraits`, `SpeedListener`, `CanopyListener`, `AegisRune`, `CustomMiningListener`.
- **Why:** Worm Form changes **SCALE** (Growth and Shrink already do), **speed** ×2 that must multiply with Swiftness, and **step height** (D24). Armor enchantment Runes map well to attributes: Respiration (oxygen bonus), Aqua Affinity (submerged mining speed), Depth Strider (water movement), Swift Sneak (sneaking speed), Feather Falling (safe fall / fall damage), Soul Speed (movement efficiency). Without one owner, features overwrite each other.
- **Proposal:** `AttributeLayers` helper: one transient modifier per (effect id, attribute), add / update / clear, tested composition rules (SCALE layers multiply).
- **Effort:** S. **Unblocks:** D18, D24.

### F12. 12 hand-written area scans (DONE: every scan uses `Shapes`; `VeinScan` stays a graph walk)
- **What:** nested `for x/y/z` loops for squares, discs, spheres, cubes.
- **Where:** `BloomModule`, `HarvestWaveModule`, `GreatDigModule`, `SphereDigListener`, `DowserShovelListener`, `FangLineListener`, `FangWaveListener`, `BlastArea` (done), `OreScan`, `VeinScan`, `LeafRules`, `TunnelScan`, `TreeScan.scanForest` (all done except `VeinScan`). `TreeDash.dash` (used by Ore, Dig and Tree Dash) moved from `gameplay.woodcutting` to `gameplay.area.Dash` (done). The other callers migrate one by one.
- **Why:** Plow is a same-height square (D26). Allay actions scan around a point (D35). Each copy is a chance to scan too much.
- **Proposal:** `foundations.area.Shapes` (pure geometry, so Foundations: `TreeScan` needs it; square, disc, box, cylinder, sphere, cube, line, cone) with caps and tests. Move `TreeDash` to `gameplay.area.Dash`.
- **Decided:** a cap that cuts the list keeps the nearest offsets, nearest first. A cap that does not cut skips the sort (Ore Sense scans 4,913 offsets on the main thread), so the order is loop order. `GreatDigModule` and `BlastArea` sort themselves (Blast keeps nearest first: face, edge, corner). Callers that cap after filtering (Bloom, Harvest Wave, Fang Wave) keep their old behaviour.
- **Effort:** S. **Unblocks:** D26, D35.

### F15. Effect visuals are inline and uneven
- **Done** (#580): `EffectUsedEvent` and visual presets.
- **What:** particles and sounds are written inside each content listener, or missing (see "Visual feedback" below).
- **Why:** D41 item 18: "using a Rune must look cool". Item 33: visuals get a design ticket first. Today changing a visual means editing gameplay code.
- **Proposal:** gameplay fires `EffectUsedEvent(player, effectId, center, blocks, radius)`. `radius` is 0 when the effect has none (Great Fell's ring and Harvest Moon's spread need it). A Visuals module plays a preset per effect id (burst at center, ring, arc, trail). Rule: one burst per use, never one particle per block (client lag).
- **Effort:** S (event + 3 presets). Each Rune's look = its own design ticket. **Unblocks:** D19 (zap arc), D25, D41-18.

### F16. "Test content" has no shared rule
- **Done** (#573): shared test-content rule.
- **What:** `Rune.isTest()` (prefix `test_`) exists for Runes only. The Rune pool filter is copied in `RuneReward` and `CacheReelModule`. Test items are registered like real ones (`test_item`, its recipe and test Blueprint were removed 2026-12-19).
- **Why:** D41-25 (test recipes in the recipe book), D23 (Transmutation never gives test Runes or Runes with no drop source).
- **Proposal:** `TestContent.isTest(id)` for every registry, and `RuneRegistry.obtainable()` (no test, has a drop source). `RecipeBook` never discovers test recipes.
- **Effort:** S. **Unblocks:** D23, D41-25.

### F17. "What does Job Level N unlock" lives in Visuals
- **What:** `visuals.unlocktree.UnlockNodes` builds unlock rows. The Unlock Tree and the wiki exporter use it.
- **Why:** the Codex Job page (D41-23) needs it too. D40 puts a Cache at **every** level: the Unlock Tree would get a node per level.
- **Proposal:** move it to `gameplay.jobs.JobUnlocks` (pure data). The Unlock Tree shows only levels with a recipe, Blueprint or a non-Common Cache (small decision); the Codex Job page and wiki show all.
- **Effort:** S. **Unblocks:** D40, D41-23, D41-24.

### F18. No loadout hooks
- **Done** (#575): loadout change event and veto hook.
- **What:** `PlayerLoadout` / `ToolLoadout` install and uninstall with no event and no veto.
- **Why:** D28: the Ender chest Rune cannot be removed or lowered while its extra rows hold items. F4 needs "loadout changed".
- **Proposal:** `LoadoutChangeEvent` (after) and a `LoadoutGuard` veto list (before, with a lang message).
- **Effort:** S. **Unblocks:** D28, F4.

### F19. `config.yml` is the last big shared file (ADR 0004)
- **What:** 1,050 lines; every feature edits it. `CoreItemsModule` (478 lines, 31 tools) is the other hot file. 108 `traitNumber("…", "…", default)` calls repeat the default in code, so code and config can disagree.
- **Why:** 1.1 runs many maps in parallel (armor, Allay, Danger, Runes, Polish).
- **Done (PR #591):** `src/main/resources/config/<module>.yml` merged into one `config.yml` at build (like lang files; duplicate key fails the build). Owners still see one file. Defaults come from the bundled file only; a missing key logs an error.
- **Effort:** M. **Unblocks:** parallel work on every 1.1 map.

### Other findings (smaller)
- **`EvokerFangs` / `Boomerang` / Plow / Replant / Bloom change the world without firing events** (`setBlockData`, `breakNaturally`). Claim plugins can't block them. Route block changes through `BlockBreaker` / a small `BlockChanger` that fires place/break events. S.
- **Broken armor still gives its Runes:** `ToolLoadout.sources` and `PlayerEffects` don't check Broken (only protection attributes are removed). Decided: D44 (no effects while Broken). S.
- **Trait text in two lang keys:** `items.json` has long `rune.trait.<id>` lines ("Right-click: digs a 3×3 tunnel…") and `trait_descriptions.json` has `rune.trait.<id>.desc`. Clean up with D41-34. S.
- **Codex "?" button (D41-32):** `CodexMenus` main page, a clickable chat link. S.
- **Broken on the first tooltip line (D41-29):** no "Broken" line exists today (only vanilla durability). Add it in `ItemRenderer`; `ItemRedrawer` must redraw at 0 durability. S.
- **Shorter tooltips (D41-34):** `ItemRenderer` lines 111–139 (slots, Capacity, Mastery) and `rune.item.lore.active_use`. S.
- **Wiki 404 (D41-24):** cause not confirmed: reproduce first. Two suspects:
  - the Job tabs are computed twice (`components/job-shell.tsx` counts with `getJobGearCounts`, `app/jobs/[id]/[tab]/page.tsx` with `getJobTools`). If they ever disagree, the shell links to a page that was never generated. Fix: one `jobTabs()` in `lib/data.ts`.
  - `wiki/README.md` says "static export", but `next.config.mjs` uses `output: "standalone"` with OpenNext on Cloudflare. Check that `/jobs/<id>/pickaxes` is in the build output.
  - S.
- **Wiki icons (D41-28) *(built)*:** favicon = Rune Codex (`wiki/app/icon.tsx`). Rune, gear and Component pages override it with `[id]/icon.tsx` (item sprite, 64px PNG = 4x, `image-rendering: pixelated`). The Repair Kit now has its own texture (#701), so it gets its own icon. S.

---

## What each 1.1 feature needs

| Feature | Reuse | New |
|---|---|---|
| **Armor Lines + Upgrades** (D7, D8) | `ArmorSpec`, `ArmorComponents` (equippable, Broken), `ToolLoadout.inherit` (Runes carry over), Upgrade recipes, `GearMenu` | `ArmorLine` builder: 1 line = 20 pieces from a table (ids, Rarity, Trait values in config, Upgrade chain). Otherwise 80 hand-written pieces in `CoreItemsModule`. 80 textures = design ticket |
| **Find for every Job** (D10–D13) | `FindRegistry`, `FindRoll`, `FindChance` | F14 sources + F2 origin |
| **Tungsten world gen** (D14) | `OreVeins` populator + `OreVein` (chance, size, Y range, replaces) | Only content: a vein `NORMAL`, `maxY -40`, `replaces` deepslate; raw / ingot / block items + smelting recipe |
| **Armor enchantment Runes, Resistances to armor** (D16, D18) | `ProtectionListener` already reads player **and** armor (`PlayerEffects`): D16 is mostly a Fits change | F11 builder; F13 attributes for Respiration, Aqua Affinity, Depth Strider, Swift Sneak, Soul Speed, Feather Falling; listeners for Thorns, Frost Walker. **Write tests for `ProtectionListener` first: it has none** |
| **Zap** (D19) | `PlayerEffects` | F4 `perPiece`, F9 phases, F15 arc visual, target picker (hostile within 5) |
| **Boomerang on 3 tools** (D20) | `Boomerang.fly` (display + sounds) | F6 harvest check; range from config (no Max Rank) |
| **Replant from inventory** (D21) | `CropReplantListener` already takes one seed | Shared `Replanter` (take 1 matching item, plant), used by tree Replant, crops, Allay Forester. `RegrowListener` (Motherroot) stays separate |
| **Transmutation** (D22, D23) | Menu framework (`Menu`, `MenuCanvas`, Drawn menus) | F16 `obtainable()`; enchanting table right-click (today `NoEnchantingListener` only cancels the vanilla enchant); design ticket first |
| **Worm Form** (D24, D25) | `Triggers.addClickUse`, Active Runes | F13 (scale, speed, step height), F5 (cooldown after end), F10 (fake trail), invisibility + "no attack / no mining" guard |
| **Plow** (D26) | Active Rune, sneak rule | F12 square; F5 fixed cooldown; till without tagging `placed` (hoe already exempt in `BlockTrackingListener`) |
| **Light Step + Capacity override** (D27) | `RuneRegistry.capacityCost` (single funnel) | F11 override; listener on `PlayerInteractEvent` PHYSICAL on farmland (none today) |
| **Ender chest rows** (D28) | `PlayerStorage` (string key/value) | ItemStack ↔ Base64 helper, a 6-row chest view, F18 veto |
| **Health bars** (D29) | — | F10 text display riding the mob, F9 range check |
| **Danger Level + mobs** (D30–D33) | Places probe (`BukkitWorldProbe`) for "underground" | New `DangerLevel` service (Gameplay) + `MobScaling` on `CreatureSpawnEvent` (none today): stats once at spawn, speed cap, type swap (no extra spawns), `/rune danger` |
| **Allay** (D34–D37) | `JobActionEvent` → XP, Cache, Quests already follow it | New `AllayService`: one per player, appears from F4 change events, follows across dimensions, can't be hurt / duplicated / leashed; actions through F6 (`ALLAY`, no durability), drops through F3; F9 ticks; F10 Prospector outlines; F11 look |
| **Quest Caches, Milestone at every level** (D40) | `Caches.create`, `CacheDrops.milestone` | `QuestTracker` gives a Cache item instead of `LootRoller` drops; default Common in `CacheDrops`; F17 tree filter |
| **Codex Job page, tooltips, Broken line, wiki** (D41) | `JobsMenu`, `ItemRenderer`, `UnlockNodes` | F17, tooltip edits, wiki tab fix |
| **ViaVersion** (D38) | Renovate | README section; CI job that starts Paper with ViaVersion + ViaBackwards. Items use the 1.21.4+ `items/` model format: older clients see plain paper |

## Visual feedback today (D41 item 18)

**No particles and no sound:**
- Active Runes: **Blast Mine, Great Blast, Ore Dash, Dig Dash, Tree Dash**.
- Area passives: **Veinminer, Treefeller, Tunnel, Sweep** (and Scythe, which uses Sweep), **Cascade**, **Leaf Fall**.
- Gear Traits: **Sandworm / Rift** tunnel, **Tunneler / Starbreaker**, **Excavator / Tidecarver** sphere, **Timberfall**, **Gourd Cleaver** vein, **Worldheart** ore pull, **Warden** sonar (outline only, no sound).

**Weak (one small burst):** Bloom, Harvest Wave, Harvest Moon / Eden, Ore Bloom (8 particles).

**OK:** Great Dig, Great Fell, Boomerang (flying item + sounds), Evoker's Hatchet and Worldfeller (fangs), Finds.

Also missing everywhere: a "ready again" cue when a cooldown ends.

## Lag risks (big fields)

1. **Block Tracking PDC scans** on every check (F8). Highest risk.
2. **Big multi-breaks in one tick:** Worldfeller up to 1,500 blocks, Harvest Moon / Eden up to 1,500 crops (radius 16), Great Fell 600. Each block runs ~15 listeners. Proposal **F7**: a per-tick block budget (e.g. 256 blocks per tick for the server), the rest next ticks. Decided: D43.
3. **Meta clones** in every listener (F4).
4. **Magnet** does `getNearbyEntities` on every block break with a Magnet tool, including each block of an area break (radius up to 32 on Timberfall / Worldfeller). Pull once per area use, not per block (F3 route stage).
5. **Big scans:** Ore Sense cube radius 8 (4,913 blocks) on a chance per stone break; Warden sonar radius 16 (35,937 blocks) every 10 s per holder. Scan with chunk snapshots or cap per tick (F12).
6. **Timers every 2 ticks** reading every player's items (F9).
7. No test measures any of this. Add a simple benchmark test for F8 and F6.

## Docs that no longer match the code

- Leftovers in the table of section 0.
- `CONTEXT.md` Find: "A Find gives no extra Job XP" vs D11 (Excavation Finds give bonus XP).
- `docs/jobs/mining.md` "Tungsten ore": "no world generation"; ADR 0006 table: "test ore". Update when D14 is built.
- `docs/design-decisions.md` Jobs: "Milestone Cache every 5 levels" (D40 changes it when built).
- ADR 0003 lists "cooldown display" under Feedback, but Trait listeners send it themselves (F5).
- ADR 0002 says Effects are "triggers + conditions + actions". In the code only 2 Triggers exist (block break, click) and most Runes register an **empty** Effect (`does(context -> {})`) as a name; a listener reads the value. Decided: D45 (amend ADR 0002).
- `CLAUDE.md` table: "Mining or Woodcutting content → `docs/jobs/<job>.md`" (Excavation, Farming, Agility exist too).
- Dead code / keys / textures: **none found** beyond the test fixtures above. Config, lang and pack files all resolve.

## Test gaps on core systems

No test at all for:
- `DropEffectsListener`, `TripleOresListener`, `BonusGemsListener`, `Smelting` (Fortune / Smelt / Silk Touch on real events). **Write before F2 / F3.**
- `ProtectionListener` (**before D16** moves it to armor).
- `CacheDropListener`, `CacheListener` (Cache drop and open), `RankUpListener`, `CraftingModule`.
- `ReplantListener`, `LeafListener`, `CropReplantListener` (**before D21**).
- `VeinScan` (Veinminer), `JobLevelListener`.
- Feedback (`ActiveRuneFeedback`, `XpFeedback`).
- 13 of 24 Rune modules and 22 of 31 item modules have no test of their own (covered partly by shared tests).
- No ArchUnit-style test for the ADR 0003 direction. Today it holds (checked by grep: only `visuals → content` imports, which is allowed). A test keeps it true for agents.

---

## Proposed map "1.1 – Foundations"

Small tickets, one PR each, each with tests. **Do not create yet.** Order = value, then blockers.

| # | Ticket | Blocked by | Size | Test that proves it |
|---|---|---|---|---|
| 1 | **Drop tests first**: MockBukkit tests for Fortune / Smelt / Silk / Triple / Double Harvest, incl. "placed origin + Tunneler" (expected to fail today) | — | S | the tests |
| 2 | **F2 `BlockOrigin`** on `RuneBlockBreakEvent` + `mayMultiply()`; remove `placedBreak` fields | 1 | S | #1 goes green |
| 3 | **F8 Block Tracking cache** | — | M | same answers + 50k benchmark |
| 4 | **F3 `DropPipeline`** (stages, one listener) | 2 | M | order test: Fortune before Triple before Magnet |
| 5 | **F16 Test content + `obtainable()`**; recipe book hides test recipes | — | S | recipe book test |
| 6 | **F18 Loadout events + veto** | — | S | veto test |
| 7 | **F4 `ActiveEffects` snapshot** (cache + change event); migrate `PlayerEffects` | 6 | M | per-piece + invalidation tests |
| 8 | **F5 `CooldownService`**; migrate 6 sites (fixes Sandworm) | 7 | S | Recharge on a click Trait |
| 9 | **F11 `RuneSpec` builder** (+ Capacity override, look); migrate the 5 helpers | 8 | M | registry snapshot test: same Runes before / after |
| 10 | **F6 `BlockBreaker`** (one service, harvest check, causes, no-durability) | 2 | M | wrong-tier block not broken; Allay break costs no durability |
| 11 | **F7 Work budget** for big breaks | 10 (D43) | M | 1,500 blocks spread over ticks, all counted once |
| 12 | **F12 `Shapes`** + move `TreeDash` | — | S | shape tests |
| 13 | **F13 `AttributeLayers`**; migrate 6 helpers | — | S | Shrink + Growth + a third layer compose |
| 14 | **F9 `Heartbeat`**; migrate the 2-tick timers | 7 | S–M | phase test (4 subscribers, 5 ticks apart) |
| 15 | **F10 `PrivateDisplays`** in Foundations; `BlockReveal` on top | — | M | `BlockReveal` tests still pass |
| 16 | **F14 Find engine v2** | 2, 10 | M | crop Find, Felled Tree Find, decay Find |
| 17 | **F15 `EffectUsedEvent`** + 3 presets | — | S | event fired by Great Dig |
| 18 | **F17 `JobUnlocks`** to gameplay | — | S | Unlock Tree + wiki export unchanged |
| 19 | **F19 Config fragments** per module | 9 | M | build fails on duplicate key |
| 20 | **ADR test** for the dependency rule | — | S | the test |

After this map: feature maps (D42 step 4) can start in parallel: Armor Lines, Allay, Danger Level, new Runes, Polish. Design tickets before implementation tickets (item 33).

---

## Docs reorganization (D42 step 3, proposal only)

**Problem:** agents read ~315 KB of docs. `design-decisions.md` alone is 106 KB on 315 very long lines; it mixes rules ("placed blocks give 0 XP") with build notes ("built #144, `FellingSessions` keeps…", class names, small decisions by Claude). Class names in docs go stale.

**Proposed layout:**

```
CLAUDE.md                  short: rules + "read these 3 files"
CONTEXT.md                 glossary only (no history, no "1.1:" notes once built)
docs/README.md             index: task → file (replaces the CLAUDE.md table)
docs/architecture.md       NEW: the shared services and when to use them (one line each)
docs/adr/                  unchanged + ADR 0007 "1.1 foundations" (F2–F19 decisions)
docs/rules/                one short file per topic, rules only:
  runes.md  capacity.md  gear.md (tools, armor lines, upgrades, Broken)
  crafting.md  quests-and-caches.md (rewards.md merged in)  anti-exploit.md
  places.md  allay.md  danger.md  menus-and-feedback.md (rules part of art-direction.md)
docs/jobs/<job>.md         numbers + content tables only
docs/art/                  art-direction.md, texture prompts, palettes
docs/history/              rework-1.1.md once built, old build notes (agents never read)
```

**Rules for every doc:**
- One topic, under ~150 lines, short lines.
- Say **the rule**, not how it is built. No class names except in `architecture.md`.
- No dates or PR numbers in rule lines (git has them).
- A decision that changes: edit the line, don't append "_removed in 1.1_" notes.

**What `CLAUDE.md` should say (short):**
1. Read `CONTEXT.md`, `docs/README.md`, `docs/architecture.md`. Then only the one `docs/rules/` file the task touches.
2. **Use the shared services in `architecture.md`. Never write your own break loop, drop change, cooldown, scan, timer or per-player display.** If none fits, say so in the PR instead of adding one.
3. ADR 0003 direction + ADR 0004 self-registering (unchanged).
4. SMALL vs BIG, PR rules, "How to test" (unchanged).
5. During 1.1 only: `docs/rework-1.1.md` wins.

---

## Answers (Alfred, 2026-12-12)

All 5 recommendations accepted. Written as D43–D47 in `docs/rework-1.1.md`.

1. **Big area effects are spread over several ticks** (F7): yes. → D43
2. **Broken armor gives no Rune or Trait effects**, same as Broken tools. → D44
3. **ADR 0002 is amended**: passive Runes are named values read by systems; Trigger / Condition only for Active Runes. → D45
4. **Thorns and Frost Walker use hidden vanilla enchantments** set only by Rune code. → D46
5. **Clients from 1.21.4 up** through ViaBackwards, said in the README. No legacy pack. → D47

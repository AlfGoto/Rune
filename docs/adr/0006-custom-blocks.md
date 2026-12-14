# 0006 — Custom Blocks: vanilla blocks in disguise

**Status:** Accepted (2026-12-05, Alfred). Amends ADR 0001 ("no genuinely new blocks").

## Context
We want new blocks: new ores (tungsten, End ores later) and slow crops (golden carrot) that reward **big fields**. ADR 0001 keeps a vanilla client: one `.jar` + the resource pack, no client mod. That still holds. The client only knows vanilla blocks, so a new block must **look like** a new block while the server **knows** what it is.

## Decision
A **Custom Block** is a vanilla block in disguise. Two kinds:

### 1. Solid: a note block on a reserved note
- Note blocks have notes 0–24. **Notes 20–24 are reserved** for solid Custom Blocks (5 slots).
- Vanilla tuning wraps **19 → 0**, so a player can never make a reserved note.
- **The note alone says which block it is.** Nothing is stored. Instrument and powered flag do not matter (the block below or redstone can change them).
- The resource pack overrides `minecraft:blockstates/note_block.json`: each reserved note points to its own model. Notes 0–19 keep the vanilla model.
- A reserved note block never changes: no tuning, no sound, no redstone or neighbour update. Explosions do not break it (like ancient debris).
- Right-clicking it uses the held item as on any other block (a block in hand is placed against it). The client thinks it clicked a note block and never predicts a placement, and the vanilla item use did not place in game (#461). So the **server places** a full solid block (stone, planks, logs...) itself, with a `BlockPlaceEvent`. Logs take their axis from the clicked face; directional blocks (furnaces, pistons) face the player. The placement runs at HIGH, so a protection plugin that cancels the click stops it. Other items keep the vanilla path. Known limit: stairs, slabs, doors and other special blocks may still not place against a Custom Block.
- **Mining:** the game thinks it is a note block (hardness 0.8, axe). While the player mines one, a temporary `block_break_speed` modifier turns that into the Custom Block's time: `pickaxe speed / hardness / 30` with a pickaxe of the right Harvest Tier, `/ 100` and **no drops** otherwise. It stacks with the speed Runes.
- **Drops:** replaced first (LOWEST), so Fortune and Magnet work on them. Silk Touch leaves Custom Blocks alone.
- **Item:** a Rune item on a **paper** base (not a block item). Right-click on a block: the server places the Custom Block and fires a `BlockPlaceEvent` (protections can refuse it; Block Tracking tags it `placed`, so no Job XP). A note block base was refused: the client predicts the placement and shows a note block for a moment.
- **Sonars:** a solid marked "ore" counts as an ore for Ore Sense, Echo, Warden Pickaxe and Worldheart (`StoneFamily.isOre(Block)`).
- **Known limit: it sounds like a note block (wood)** when mined, placed or walked on. The client picks sounds from the vanilla block, and the pack can only change a sound for every block that uses it. The only fix: mute every wood sound in the pack, then have the server play them again for every real wood block (hits, breaks, places, footsteps of every player). Possible, but costly and risky: not done (Alfred, 2026-12-05).
- **Known limit:** a note block a player tuned to 20–24 *before* this change now shows as that Custom Block.

### 2. Crop: a vanilla crop with a tag
- A crop block (carrots…) with a tag in the chunk's PersistentDataContainer (one long array per crop id, like Block Tracking).
- It **looks like the vanilla crop**. Gold sparkles (Visuals, a few per player, only near them) let players spot it. A retextured tripwire (a real golden carrot look, no lag) stays possible later: only the look changes, not the gameplay.
- Display entities were refused: one entity per crop lags big fields, and big fields are the point.
- Growth: vanilla growth steps go through 1 time in `growth-slowdown`. Bone meal (and any instant growth) does nothing.
- The tag goes when the block breaks or something is planted there. A tag left on a block that is no longer the crop is ignored.
- Known limit: a crop broken by something else than a player (trampled, water) drops the vanilla crop's drops.

### 3. Generation
- Solids **can** generate in **new chunks** with a `BlockPopulator` (`OreVeins`: small clumps, Y range, chance per chunk). Old chunks are never changed.
- No Custom Block generates for now (Alfred, 2026-12-05).

### 4. Code (ADR 0003 families)
- **Foundations** `foundations.customblocks`: `CustomBlock`, `ReservedNotes`, the `CustomBlocks` service (which Custom Block is at a position) and its guard listener.
- **Gameplay** `gameplay.customblocks`: `CustomBlockRules` (mining, drops, crops), `OreVeins` (generation), the listeners. Job XP: `BlockActions.registerCustom(id, …)`; a Custom Block never uses its disguise's XP.
- **Content** `content.customblocks`: the blocks themselves, numbers in `custom-blocks.<id>` in `config.yml`.
- **Visuals** `visuals.customblocks`: crop sparkles, refusal messages.
- Textures: `tools/texture-gen/v3/blocks.py` (`BLOCKS` = textures, `NOTES` = the note of each solid, must match the Java). `export_all.py blocks` writes the textures, models and the note block blockstate.

## First Custom Blocks (2026-12-05)
| Block | Kind | Rules (config `custom-blocks.<id>`) |
|---|---|---|
| Golden carrot | crop on carrots | Planted with a golden carrot on farmland, **Farming Level 20**. Grows **×10 slower**. **10 XP** (carrot ×10). Ripe: 2–4 golden carrots; young: its golden carrot back. Replant (hoe) skips it: it would come back as a plain carrot. |
| Tungsten ore | solid, **note 20** | **A real ore** (D14): drops raw tungsten; generates in new chunks, **deepslate only, Y −64 to −41**, about 1 vein per 25 chunks (D14 part 2). Also `/rune give tungsten_ore`. Epic item. Hardness 10, iron pickaxe or better. 80 Mining XP if natural. Drops **raw tungsten** (1.1; the ore item still places it). Texture: deepslate iron ore with steel-blue spots. |
| Raw tungsten, tungsten ingot, tungsten block | **items, not blocks** | The tungsten chain (1.1, D14 part 1): ore → raw tungsten → (furnace) ingot → 9 ingots = block. The block is an item only, never placed: no note used. It still **looks like a 3D cube** (item model, `cube_all`), so it is not a Custom Block. |

## Consequences
- New ores and crops without a client mod.
- 5 solid slots for now. More slots later = also key on the instrument (fragile: the block below changes it), or another hijacked block.
- Players can still use note blocks, notes 0–19.

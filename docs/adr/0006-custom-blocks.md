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
- **Mining:** the game thinks it is a note block (hardness 0.8, axe). While the player mines one, a temporary `block_break_speed` modifier turns that into the Custom Block's time: `pickaxe speed / hardness / 30` with a pickaxe of the right Harvest Tier, `/ 100` and **no drops** otherwise. It stacks with the speed Runes.
- **Drops:** replaced first (LOWEST), so Fortune and Magnet work on them. Silk Touch leaves Custom Blocks alone.
- **Item:** a Rune item on a note block base. Placing it puts the Custom Block back, tagged `placed` (no Job XP).
- **Sonars:** a solid marked "ore" counts as an ore for Ore Sense, Echo, Warden Pickaxe and Worldheart (`StoneFamily.isOre(Block)`).
- **Known limit:** the client plays wood sounds (note block) when mining or walking on it. Fixing it needs the wood sounds muted in the pack and replayed by the server: later, if it bothers players.
- **Known limit:** a note block a player tuned to 20–24 *before* this change now shows as that Custom Block.

### 2. Crop: a vanilla crop with a tag
- A crop block (carrots…) with a tag in the chunk's PersistentDataContainer (one long array per crop id, like Block Tracking).
- It **looks like the vanilla crop**. Gold sparkles (Visuals, a few per player, only near them) let players spot it. A retextured tripwire (a real golden carrot look, no lag) stays possible later: only the look changes, not the gameplay.
- Display entities were refused: one entity per crop lags big fields, and big fields are the point.
- Growth: vanilla growth steps go through 1 time in `growth-slowdown`. Bone meal (and any instant growth) does nothing.
- The tag goes when the block breaks or something is planted there. A tag left on a block that is no longer the crop is ignored.
- Known limit: a crop broken by something else than a player (trampled, water) drops the vanilla crop's drops.

### 3. Generation
- Solids can generate in **new chunks** with a `BlockPopulator` (small clumps, Y range, chance per chunk, in config). Old chunks are never changed.

### 4. Code (ADR 0003 families)
- **Foundations** `foundations.customblocks`: `CustomBlock`, `ReservedNotes`, the `CustomBlocks` service (which Custom Block is at a position) and its guard listener.
- **Gameplay** `gameplay.customblocks`: `CustomBlockRules` (mining, drops, crops), `OreVeins` (generation), the listeners. Job XP: `BlockActions.registerCustom(id, …)`; a Custom Block never uses its disguise's XP.
- **Content** `content.customblocks`: the blocks themselves, numbers in `custom-blocks.<id>` in `config.yml`.
- **Visuals** `visuals.customblocks`: crop sparkles, refusal messages.
- Textures: `tools/texture-gen/v3/blocks.py` (`BLOCKS` = textures, `NOTES` = the note of each solid, must match the Java). `export_all.py blocks` writes the textures, models and the note block blockstate.

## First Custom Blocks (2026-12-05)
| Block | Kind | Rules (config `custom-blocks.<id>`) |
|---|---|---|
| Golden carrot | crop on carrots | Planted with a golden carrot on farmland, **Farming Level 20**. Grows **×10 slower**. **10 XP** (carrot ×10). Ripe: 2–4 golden carrots; young: its golden carrot back. |
| Tungsten ore | solid, **note 20** | Epic item. Hardness 10, iron pickaxe or better. **80 Mining XP** (ancient debris 60). Overworld: Y −64 to −58 in deepslate/tuff, 8% of chunks, 1–3 blocks. Nether: Y 8 to 22 in netherrack/basalt/blackstone, 10% of chunks, 1–2 blocks (rarer than ancient debris). Drops itself, like ancient debris. Texture: deepslate iron ore with steel-blue spots. |

## Consequences
- New ores and crops without a client mod.
- 5 solid slots for now. More slots later = also key on the instrument (fragile: the block below changes it), or another hijacked block.
- Players can still use note blocks, notes 0–19.

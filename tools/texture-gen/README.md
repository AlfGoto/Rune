# texture-gen

Python scripts that draw every Rune item texture (16×16), armor icon, worn armor layer (64×32) and menu background. Art rules: `docs/art-direction.md`.

```
pip install pillow
(cd tools/texture-gen && npm install minecraft-assets)   # vanilla 26.1 textures used as templates and palettes
MC_ASSETS=/path/to/26.x/assets/minecraft/textures python3 tools/texture-gen/export_all.py
```

## v3/ — items, armor (current)
- `pix.py`: 16×16 helper (remap, tint, ASCII grids, sprite sheets). Finds vanilla textures in `node_modules/minecraft-assets` or `$MC_ASSETS_26`.
- `palettes.py`: one ramp `[dark, mid, light, highlight]` per material, sampled from a vanilla texture. A colour change is a one-line edit.
- `kit.py`: vanilla pickaxe/axe templates and the Tinkers-style parts (head, knot, grip, pommel, finial, band, double-bit) + the Rarity ladder.
- `tools.py`: declarative list of pickaxes, axes, shovels and hoes (`PICKAXES`, `AXES`, `SHOVELS`, `HOES`), relic post-effects.
- `components.py`: the 7 shared components as ASCII grids.
- `runes.py`: Runes as layers (stone per Rarity, logo per Rune, socket per variant, Roman Rank numeral), Legendary sparkles animation. Rules: `docs/art-direction.md`, "Runes".
- `caches.py`: Rune Caches (one per Rarity, sealed coffer) and the Rune Codex (vanilla book).
- `cursed.py`: the Cursed tier (animated stone, gem, name colour, Cache, reel images) and the logos of the 14 Cursed Runes, Veinstrike, Quicksand and Echo. `export_all.py cursed` exports only them. Rules: `docs/art-direction.md`, "Cursed Runes".
- `blueprints.py`: Blueprints as layers (paper + ink drawing generated from the exported item texture). List `BLUEPRINTS`; `export_all.py blueprints` exports only them. Rules: `docs/art-direction.md`, "Blueprint".
- `bulwark.py`, `gale.py`, `storm.py`, `verdant.py`: the four 1.1 armor lines (worn layers 64×32 + 16×16 icons). `bulwark.py` holds the shared engine (`Face`, `paint`, ramps); the others import it. `export_all.py armor` exports only them. Rules: `docs/art-direction.md`, "Armor lines".
- `weapons.py`: Combat & Archery swords (vanilla `iron_sword` template) and bows (`bow` + 3 pulling frames). `export_all.py weapons` exports only them and the Runes.
- `blades_polish.py`: final look of the swords and daggers, on top of `weapons.py` and the PNGs in `blades_base/`. Exported by `export_all.py weapons`.
- `crossbows.py`: the 3 crossbows, 6 frames each (vanilla crossbow frames recoloured by part). Exported by `export_all.py weapons`.
- `wands.py`: Combat & Archery wands (one frame each, staff on the vanilla stick diagonal, crystal tip in the laser colour). Drawn from scratch, no vanilla template. `export_all.py wands` exports only them.
- `fish.py`, `fishing_items.py`: Fishing fish (raw + cooked), Finds and the old boot, as ASCII maps. `rods.py` (Swift), `rods_other.py` (Lucky, Bountiful, Magma), `rods_top.py` (Legendary + Leviathan animation): the rods and their cast textures. Validated canvas maps, do not redraw. `export_all.py fishing` exports only them, the Fishing Runes and the Job icons. Rules: `docs/art-direction.md`, "Fishing".
- `icarus.py`: Icarus (animated icon, worn chestplate, wings) and the Elytra Rune wings, as maps on the `bulwark.py` engine. `export_all.py agility` exports only them, plus the `equipment/<asset>_gliding.json` files (every chestplate with its wings): run it after adding an armor line.
- `menus.py`: menu backgrounds and Job ribbons (`JOB_COLOURS`). `export_all.py menus` exports only them.
- `runes_boards.py`: Design-canvas artboards for the Runes.
- `boards.py`, `preview.py`: contact sheets for the Design canvas / quick PNG previews (not used by the export).

## v2 (legacy) — menus
- `gui.py` (+ `legacy_kit.py`, `legacy_pix.py`): chest-menu backgrounds (`codex_main`, `rune_loadout`) and the in-slot menu icons. `MC_ASSETS` (vanilla `gui/container/generic_54.png`) is only needed for the backgrounds.

`export_all.py` writes PNGs, item definitions, models and equipment definitions into `src/main/resources/pack/assets/rune/` (Gradle builds the list of pack files itself). Not part of the Gradle build.

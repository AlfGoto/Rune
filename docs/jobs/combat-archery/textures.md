# Combat & Archery textures

Art rules: `../../art-direction.md`, "Combat & Archery".

Drawn by `tools/texture-gen/v3/weapons.py` (weapons) and `runes.py` (Rune logos); export with `python3 tools/texture-gen/export_all.py weapons`. Validated by Alfred on the Design canvas "Rune textures — Combat & Archery" (https://claude.ai/artifact/GGPMHV82CUBN26T9q8WW5S), 2026-12-20.

**(batch 1)**
- Swords (`minecraft:item/handheld`): `flint_sword`, `bone_sword`, `ironbound_sword`, `tempered_blade`, `blaze_sword`, `obsidian_blade`, `kingsblade`.
- Bows: `hunters_bow`, `recurve_bow`, `longbow`, `scoped_bow`, `storm_bow`, `skypiercer`, each with `_pulling_0` / `_1` / `_2`. The item definition follows the draw like the vanilla bow (`using_item` + `use_duration`).
- Rune logos: Damage, Attack Speed, Smite, Bane of Arthropods, Blade Orbit, Turret, Multishot, Laser, Arrow Rain, Wither, Allay Squire, Allay Marksman, Allay Medic (Boomerang keeps its logo).
- Item definitions (`items/<id>.json`) for all of the above are in the pack already. Decided (Alfred, 2026-12-20): keep them. They do nothing until the item exists, and each item's ticket uses them as they are (no new item definition, no change to the exporter). Don't remove them in a review.

**(batch 2, design ticket #822, validated on the canvas board "Daggers and Relics", 2026-12-21)**
- Daggers (`minecraft:item/handheld`): `flint_knife`, `fang_dagger`, `shadow_dagger`, `phantom_dagger`. The Flint Knife item uses its texture (it used the `test_dagger` placeholder).
- Combat Relics: `wither_blade`, `wardens_fang`, Fused `oblivion`. Each is animated (6-frame strip + `.png.mcmeta`, frametime 5), like every Relic.
- Archery Relics: `phoenix_bow` (+ `_pulling_0..2`, red-orange feather limbs, flame edge and string) and the `ghast_wand` animation, added with #838.
- The 4 daggers, Wither Blade and Oblivion start from the validated PNGs in `tools/texture-gen/v3/blades_base/`; the final look is made by `blades_polish.py` (batch 3). Warden's Fang and the Archery Relics are copied from the canvas as validated, with no generator yet: redraw them in `tools/texture-gen/` before changing them.

**(batch 3, validated on the canvas boards "Swords and daggers polish" and "Crossbows", 2026-12-22)**
- Crossbows (`tools/texture-gen/v3/crossbows.py`): `iron_crossbow`, `repeater`, `siege_crossbow`, each with `_pulling_0..2`, `_arrow` and `_firework`. The item definition follows the vanilla crossbow (`charge_type`, then `using_item` + `crossbow/pull`).
- Light polish of the 9 swords and 4 daggers (`tools/texture-gen/v3/blades_polish.py`): same shapes, clearer materials, and the outline goes all the way round every sword tip.

**(batch 4, 2026-12-22, #823)**
- Sunfire's animation (`wands.sunfire_frames`, 6 frames).
- Job icons (sword, bow) in `icons.py`, and the Job page ribbons (Combat red, Archery purple) in `menus.py`.
- Kingsblade, Skypiercer and Starfall Wand have their Blueprint drawings, made by `tools/texture-gen/v3/blueprints.py`.

"""Rebuild every Rune texture into the plugin's resource pack.

    pip install pillow
    (cd tools/texture-gen && npm install minecraft-assets)      # vanilla 26.1 textures for the v3 generator
    MC_ASSETS=/path/to/extracted/26.x/assets/minecraft/textures python3 tools/texture-gen/export_all.py

MC_ASSETS is only needed for the menu backgrounds (gui.py starts from vanilla gui/container/generic_54.png).
Items come from v3/ (tools.py, components.py, ...).
Writes PNGs, item definitions, models and equipment definitions under src/main/resources/pack/assets/rune/.
The list of pack files is built by Gradle (packIndex task).

    python3 tools/texture-gen/export_all.py blueprints   # only the Blueprints (v3/blueprints.py)
    python3 tools/texture-gen/export_all.py blocks       # only the Custom Blocks (v3/blocks.py)
    python3 tools/texture-gen/export_all.py armor        # only the armor lines (v3/bulwark.py, gale.py, storm.py, verdant.py)
    python3 tools/texture-gen/export_all.py weapons      # only the swords, daggers, bows (v3/weapons.py, blades_polish.py), crossbows (v3/crossbows.py) and the Runes (v3/runes.py)
    python3 tools/texture-gen/export_all.py wands        # only the wands (v3/wands.py, no vanilla assets needed)
    python3 tools/texture-gen/export_all.py fishing      # only Fishing: fish, Finds, rods, Fishing Runes, Job icons
    python3 tools/texture-gen/export_all.py agility      # only Icarus and the wings (v3/icarus.py, no vanilla assets needed)
    python3 tools/texture-gen/export_all.py cursed       # only the Cursed tier: stones, 17 logos, gem, Cache, reel images (v3/cursed.py)
    python3 tools/texture-gen/export_all.py menus        # only the menus and Job ribbons (v3/menus.py)
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, 'v3'))
import blueprints  # noqa: E402  (v3, needs no vanilla assets)
import bulwark, gale, storm, verdant  # noqa: E402  (v3 armor lines, need no vanilla assets)
import icarus  # noqa: E402  (v3 Icarus and the wings, need no vanilla assets)
import wands  # noqa: E402  (v3 wands, need no vanilla assets)
import fish, fishing_items, rods, rods_other, rods_top  # noqa: E402  (v3 Fishing items, need no vanilla assets)
if sys.argv[1:] == ['weapons']:
    import weapons, blades_polish, crossbows, runes, caches, cursed  # noqa: E402  (v3, vanilla 26.1 item textures as templates)
elif sys.argv[1:] == ['fishing']:
    import runes, icons  # noqa: E402  (v3, the Rune palettes read vanilla textures)
elif sys.argv[1:] == ['cursed']:
    import runes, icons, menus, cursed  # noqa: E402  (v3, the Rune palettes read vanilla textures)
elif sys.argv[1:] == ['menus']:
    import menus  # noqa: E402  (v3)
elif sys.argv[1:] not in (['blueprints'], ['blocks'], ['armor'], ['wands'], ['agility']):
    import weapons, blades_polish, crossbows  # noqa: E402  (v3 swords, daggers, bows and crossbows)
    import gui  # noqa: E402  (v2 kit/pix: menus)
    import tools, components, finds, items, runes, caches, icons, menus, relic_animations, god_emperor, cursed  # noqa: E402  (v3)

ROOT = os.path.abspath(os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'pack'))
PACK = os.path.join(ROOT, 'assets', 'rune')


def write_json(path, data):
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def item_files(key, img, parent):
    img.save(os.path.join(PACK, 'textures', 'item', key + '.png'))
    write_json(os.path.join(PACK, 'items', key + '.json'),
               {"model": {"type": "minecraft:model", "model": "rune:item/" + key}})
    write_json(os.path.join(PACK, 'models', 'item', key + '.json'),
               {"parent": parent, "textures": {"layer0": "rune:item/" + key}})
    return ['assets/rune/items/%s.json' % key, 'assets/rune/models/item/%s.json' % key,
            'assets/rune/textures/item/%s.png' % key]


def save_frames(frames, rel, frametime=None, interpolate=None):
    """One PNG; several frames = a vertical strip + .mcmeta (animated texture)."""
    from pix import Pix
    path = os.path.join(PACK, 'textures', rel + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    strip = Pix(16, 16 * len(frames))
    for i, f in enumerate(frames):
        strip.blit(f, 0, 16 * i)
    strip.save(path)
    out = ['assets/rune/textures/%s.png' % rel]
    if len(frames) > 1:
        meta = {"frametime": frametime or runes.FRAMETIME}
        if interpolate is not None:
            meta["interpolate"] = interpolate
        with open(path + '.mcmeta', 'w') as f:   # one line: same bytes as before for the Rune bases
            f.write(json.dumps({"animation": meta}) + '\n')
        out.append('assets/rune/textures/%s.png.mcmeta' % rel)
    return out


def rune_files(only=None):
    """Runes are layered (docs/art-direction.md, "Runes"): stone + logo (+ socket) + Rank numeral.
    Item definition rune:<id> picks the Rank model from custom_model_data floats[0] (the Rank).
    `only` = a list of Rune ids without variants: just their logos, models and item definitions."""
    lines = []
    ids = only or list(runes.RUNES)
    for r in [] if only else runes.RARITIES:
        lines += save_frames(runes.legendary_frames() if r == 'legendary' else [runes.base(r)], 'item/rune/base/' + r)
        lines += save_frames(runes.allay_frames() if r == 'legendary' else [runes.allay_base(r)], 'item/rune/base/allay_' + r)
    for rid in ids:
        lines += save_frames([runes.logo(rid)], 'item/rune/logo/' + rid)
    for rid, vs in ({} if only else runes.VARIANTS).items():
        for v, mat in vs.items():
            if mat:
                lines += save_frames([runes.socket(rid, mat)], 'item/rune/socket/' + v)
    for n in [] if only else range(1, runes.MAX_NUMERAL + 1):
        lines += save_frames([runes.numeral(n)], 'item/rune/rank/%d' % n)
        lines += save_frames([runes.numeral(n, True)], 'item/rune/rank/%d_max' % n)

    def one(item_id, rid, variant):
        rarity, max_rank = runes.variant_rarity(rid, variant), runes.variant_max_rank(rid, variant)
        layers = ['rune:item/rune/base/' + runes.base_name(rid, rarity), 'rune:item/rune/logo/' + rid]
        if variant and runes.VARIANTS[rid][variant]:
            layers.append('rune:item/rune/socket/' + variant)
        out = []

        def model(name, extra):
            tex = {'layer%d' % i: t for i, t in enumerate(layers + extra)}
            write_json(os.path.join(PACK, 'models', 'item', 'rune', name + '.json'),
                       {"parent": "minecraft:item/generated", "textures": tex})
            out.append('assets/rune/models/item/rune/%s.json' % name)
            return {"type": "minecraft:model", "model": "rune:item/rune/" + name}
        if max_rank == 1:
            definition = model(item_id, [])
        else:
            top = max_rank or runes.MAX_NUMERAL
            # Ranks above XX show XX: one model per Rank up to XX, plus the Max Rank (gold XX) when it is higher
            shown = list(range(1, min(top, runes.MAX_NUMERAL) + 1)) + ([top] if top > runes.MAX_NUMERAL else [])
            ranks = {n: model('%s_%d' % (item_id, n), ['rune:item/rune/rank/%d%s' % (min(n, runes.MAX_NUMERAL),
                                                                                        '_max' if n == max_rank else '')])
                     for n in shown}
            definition = {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": 0,
                          "entries": [{"threshold": n, "model": m} for n, m in ranks.items() if n > 1],
                          "fallback": ranks[1]}
        write_json(os.path.join(PACK, 'items', item_id + '.json'), {"model": definition})
        out.append('assets/rune/items/%s.json' % item_id)
        return out

    os.makedirs(os.path.join(PACK, 'models', 'item', 'rune'), exist_ok=True)
    for rid in ids:
        if rid in runes.VARIANTS:
            for v in runes.VARIANTS[rid]:
                lines += one(v, rid, v)  # a variant key is its Rune id (e.g. fire_protection)
        else:
            lines += one(rid, rid, None)
    if only:
        return lines
    # Rune Caches (legendary animated) and the Rune Codex
    for r in runes.RARITIES:
        key = 'rune_cache_' + r
        lines += save_frames(caches.cache_frames(r), 'item/' + key)
        write_json(os.path.join(PACK, 'items', key + '.json'), {"model": {"type": "minecraft:model", "model": "rune:item/" + key}})
        write_json(os.path.join(PACK, 'models', 'item', key + '.json'), {"parent": "minecraft:item/generated", "textures": {"layer0": "rune:item/" + key}})
        lines += ['assets/rune/items/%s.json' % key, 'assets/rune/models/item/%s.json' % key]
    lines += item_files('rune_codex', caches.codex().im, 'minecraft:item/generated')
    return lines + cursed_tier_files()


def cursed_tier_files():
    """The Cursed tier (v3 cursed.py): animated stones (normal, Allay) and the animated Cursed Cache."""
    lines = []
    for name, allay in (('cursed', False), ('allay_cursed', True)):
        lines += save_frames(runes.cursed_frames(allay), 'item/rune/base/' + name, cursed.FRAMETIME)
    key = 'rune_cache_cursed'
    lines += item_files(key, cursed.cache_frame(0).im, 'minecraft:item/generated')
    return lines + save_frames(cursed.cache_frames(), 'item/' + key, cursed.FRAMETIME)


def cursed_reel_files():
    """The two Cursed images of the Cache opening menu, and the rune:menus font that lists them."""
    out = []
    for name, im, _top, _ch in menus.images():
        if name in ('reel_glow_cursed', 'reel_cache_cursed'):
            im.save(os.path.join(PACK, 'textures', 'gui', 'menu', name + '.png'))
            out.append('assets/rune/textures/gui/menu/%s.png' % name)
    write_json(os.path.join(PACK, 'font', 'menus.json'), menus.font())
    return out + ['assets/rune/font/menus.json']


def icon_files():
    """Rarity icons (\ue000 Common .. \ue004 Legendary, \ue005 Cursed) and Job icons (\ue010 Mining, \ue011 Woodcutting):
    one bitmap row each in the rune:glyphs font."""
    icons.strip().save(os.path.join(PACK, 'textures', 'font', 'rarity.png'))
    icons.job_strip().save(os.path.join(PACK, 'textures', 'font', 'jobs.png'))
    font = {"providers": [
        {"type": "bitmap", "file": "rune:font/placeholder.png", "height": 8, "ascent": 7, "chars": ["\ue0ff"]},
        {"type": "bitmap", "file": "rune:font/rarity.png", "height": 8, "ascent": 7, "chars": [icons.chars()]},
        {"type": "bitmap", "file": "rune:font/jobs.png", "height": 8, "ascent": 7, "chars": [icons.job_chars()]},
    ]}
    write_json(os.path.join(PACK, 'font', 'glyphs.json'), font)
    return ['assets/rune/textures/font/rarity.png', 'assets/rune/textures/font/jobs.png',
            'assets/rune/font/glyphs.json']


def menu_files():
    """Menu backgrounds v3 + live images (font rune:menus), menu text fonts, the invisible and reroll items."""
    from PIL import Image
    import menufont
    out = []
    gui = os.path.join(PACK, 'textures', 'gui', 'menu')
    os.makedirs(gui, exist_ok=True)
    for name in menus.BACKGROUNDS:
        menus.BACKGROUND_DRAW[name]().save(os.path.join(gui, name + '.png'))
        out.append('assets/rune/textures/gui/menu/%s.png' % name)
    for name, im, _top, _ch in menus.images():
        im.save(os.path.join(gui, name + '.png'))
        out.append('assets/rune/textures/gui/menu/%s.png' % name)
    write_json(os.path.join(PACK, 'font', 'menus.json'), menus.font())
    out.append('assets/rune/font/menus.json')
    out += menufont.export(os.path.join(PACK, 'textures'), os.path.join(ROOT, '..', 'menu_font.json'))
    out += item_files('menu_blank', Image.new('RGBA', (16, 16), (0, 0, 0, 0)), 'minecraft:item/generated')
    out += item_files('menu_empty', menus.empty_item(), 'minecraft:item/generated')
    for job in menus.LOCKED_ICONS:
        out += item_files('menu_locked_' + job, menus.locked_icon(job), 'minecraft:item/generated')
    return out


def blueprint_files():
    """Blueprints (docs/art-direction.md, "Blueprint"): paper + ink layers. Reads the exported item textures, so it
    runs after them. Item definition rune:blueprint picks the drawing from custom_model_data strings[0] (the
    Blueprint id); an id with no drawing shows the plain paper."""
    out = []
    os.makedirs(os.path.join(PACK, 'textures', 'item', 'blueprint', 'ink'), exist_ok=True)
    os.makedirs(os.path.join(PACK, 'models', 'item', 'blueprint'), exist_ok=True)
    blueprints.paper().save(os.path.join(PACK, 'textures', 'item', 'blueprint', 'paper.png'))
    out.append('assets/rune/textures/item/blueprint/paper.png')
    write_json(os.path.join(PACK, 'models', 'item', 'blueprint.json'),
               {"parent": "minecraft:item/generated", "textures": {"layer0": "rune:item/blueprint/paper"}})
    out.append('assets/rune/models/item/blueprint.json')
    cases = []
    for bid in blueprints.BLUEPRINTS:
        blueprints.ink(bid).save(os.path.join(PACK, 'textures', 'item', 'blueprint', 'ink', bid + '.png'))
        write_json(os.path.join(PACK, 'models', 'item', 'blueprint', bid + '.json'),
                   {"parent": "minecraft:item/generated",
                    "textures": {"layer0": "rune:item/blueprint/paper", "layer1": "rune:item/blueprint/ink/" + bid}})
        out += ['assets/rune/textures/item/blueprint/ink/%s.png' % bid, 'assets/rune/models/item/blueprint/%s.json' % bid]
        cases.append({"when": bid, "model": {"type": "minecraft:model", "model": "rune:item/blueprint/" + bid}})
    paper = {"type": "minecraft:model", "model": "rune:item/blueprint"}
    definition = ({"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0,
                   "cases": cases, "fallback": paper} if cases else paper)
    write_json(os.path.join(PACK, 'items', 'blueprint.json'), {"model": definition})
    out.append('assets/rune/items/blueprint.json')
    return out


def block_files():
    """Custom Blocks (ADR 0006): texture, cube_all block model and an item definition that shows the block."""
    import blocks
    for d in ('textures/block', 'models/block', 'items'):
        os.makedirs(os.path.join(PACK, d), exist_ok=True)
    out = []
    for key, draw in blocks.BLOCKS.items():
        draw().im.save(os.path.join(PACK, 'textures', 'block', key + '.png'))
        write_json(os.path.join(PACK, 'models', 'block', key + '.json'),
                   {"parent": "minecraft:block/cube_all", "textures": {"all": "rune:block/" + key}})
        write_json(os.path.join(PACK, 'items', key + '.json'),
                   {"model": {"type": "minecraft:model", "model": "rune:block/" + key}})
        out += ['assets/rune/items/%s.json' % key, 'assets/rune/models/block/%s.json' % key,
                'assets/rune/textures/block/%s.png' % key]
    # Note block: notes 0-24 keyed on the note only (instrument and powered do not matter, ADR 0006).
    by_note = {note: key for key, note in blocks.NOTES.items()}
    variants = {'note=%d' % n: {"model": ("rune:block/" + by_note[n]) if n in by_note else "minecraft:block/note_block"}
                for n in range(25)}
    states = os.path.join(ROOT, 'assets', 'minecraft', 'blockstates')
    os.makedirs(states, exist_ok=True)
    write_json(os.path.join(states, 'note_block.json'), {"variants": variants})
    out.append('assets/minecraft/blockstates/note_block.json')
    return out


def weapon_files():
    """Combat & Archery weapons (docs/jobs/combat-archery.md). Swords and daggers (v3 weapons.py, then
    blades_polish.py): one handheld item; a Relic's PNG is a 6-frame strip, its .mcmeta is already in the pack.
    Bows: 4 textures (idle + pulling_0..2) and an item definition that follows the draw like the vanilla bow."""
    out = []
    tex = weapons.build_all()
    for key, img in blades_polish.build().items():
        out += item_files(key, img, 'minecraft:item/handheld')
    for spec in weapons.BOWS:
        key = spec[0]
        for f in weapons.BOW_FRAMES:
            name = key + f[3:]
            tex[name].im.save(os.path.join(PACK, 'textures', 'item', name + '.png'))
            write_json(os.path.join(PACK, 'models', 'item', name + '.json'),
                       {"parent": "minecraft:item/bow", "textures": {"layer0": "rune:item/" + name}})
            out += ['assets/rune/models/item/%s.json' % name, 'assets/rune/textures/item/%s.png' % name]

        def m(suffix):
            return {"type": "minecraft:model", "model": "rune:item/" + key + suffix}
        write_json(os.path.join(PACK, 'items', key + '.json'), {"model": {
            "type": "minecraft:condition", "property": "minecraft:using_item", "on_false": m(''),
            "on_true": {"type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.05,
                        "fallback": m('_pulling_0'),
                        "entries": [{"threshold": 0.65, "model": m('_pulling_1')},
                                    {"threshold": 0.9, "model": m('_pulling_2')}]}}})
        out.append('assets/rune/items/%s.json' % key)
    return out + crossbow_files()


def crossbow_files():
    """Crossbows (v3 crossbows.py): 6 textures each and the vanilla crossbow item definition (loaded arrow, loaded
    firework, else idle / 3 pull steps). The hidden test_crossbow shows the Iron Crossbow."""
    out = []
    for name, p in crossbows.build().items():
        p.im.save(os.path.join(PACK, 'textures', 'item', name + '.png'))
        write_json(os.path.join(PACK, 'models', 'item', name + '.json'),
                   {"parent": "minecraft:item/crossbow", "textures": {"layer0": "rune:item/" + name}})
        out += ['assets/rune/models/item/%s.json' % name, 'assets/rune/textures/item/%s.png' % name]
    for item_id, look in [(k, k) for k in crossbows.XBOWS] + [('test_crossbow', 'iron_crossbow')]:
        def m(suffix):
            return {"type": "minecraft:model", "model": "rune:item/" + look + suffix}
        write_json(os.path.join(PACK, 'items', item_id + '.json'), {"model": {
            "type": "minecraft:select", "property": "minecraft:charge_type",
            "cases": [{"when": "arrow", "model": m('_arrow')}, {"when": "rocket", "model": m('_firework')}],
            "fallback": {
                "type": "minecraft:condition", "property": "minecraft:using_item", "on_false": m(''),
                "on_true": {"type": "minecraft:range_dispatch", "property": "minecraft:crossbow/pull",
                            "fallback": m('_pulling_0'),
                            "entries": [{"threshold": 0.58, "model": m('_pulling_1')},
                                        {"threshold": 1.0, "model": m('_pulling_2')}]}}}})
        out.append('assets/rune/items/%s.json' % item_id)
    return out


def wand_files():
    """Combat & Archery wands (v3 wands.py): one handheld frame each (a wand fires a laser, no pull frames).
    Sunfire is animated by wands.py. The Ghast Wand strip comes from the canvas, no generator: never overwritten."""
    out = []
    for key, _name, _rarity, _colour, draw, _desc in wands.WANDS:
        strip = os.path.join(PACK, 'textures', 'item', key + '.png')
        keep = open(strip, 'rb').read() if key == 'ghast_wand' and os.path.exists(strip) else None
        out += item_files(key, draw().image(), 'minecraft:item/handheld')
        if keep:
            with open(strip, 'wb') as f:
                f.write(keep)
        if key == 'sunfire':
            out += strip_files(wands.sunfire_frames(), key)
    return out


def strip_files(frames, key, frametime=5):
    """A Relic-style animated item texture: 16x16 frames stacked in one PNG + its .mcmeta."""
    from PIL import Image
    path = os.path.join(PACK, 'textures', 'item', key + '.png')
    strip = Image.new('RGBA', (16, 16 * len(frames)), (0, 0, 0, 0))
    for i, f in enumerate(frames):
        strip.paste(f, (0, 16 * i))
    strip.save(path)
    with open(path + '.mcmeta', 'w') as f:
        f.write(json.dumps({"animation": {"frametime": frametime, "interpolate": False}}) + '\n')
    return ['assets/rune/textures/item/%s.png' % key, 'assets/rune/textures/item/%s.png.mcmeta' % key]


def agility_files():
    """Icarus and the wings of the Elytra Rune (v3 icarus.py). The equipment file rune:icarus has the chestplate
    only: a "wings" layer also shows on the ground, and the wings must only show while gliding."""
    out = item_files('icarus', icarus.icon(), 'minecraft:item/generated')
    out += strip_files(icarus.icon_frames(), 'icarus', icarus.FRAMETIME)
    for layer, key, draw in (('humanoid', 'icarus', icarus.worn), ('wings', 'icarus', icarus.icarus_wings),
                             ('wings', 'elytra_rune', icarus.elytra_rune_wings)):
        os.makedirs(os.path.join(PACK, 'textures', 'entity', 'equipment', layer), exist_ok=True)
        draw().save(os.path.join(PACK, 'textures', 'entity', 'equipment', layer, key + '.png'))
        out.append('assets/rune/textures/entity/equipment/%s/%s.png' % (layer, key))
    write_json(os.path.join(PACK, 'equipment', 'icarus.json'), {"layers": {"humanoid": [{"texture": "rune:icarus"}]}})
    out.append('assets/rune/equipment/icarus.json')
    return out + gliding_files()


# The vanilla leather chestplate, the look of a Rune chestplate with no equipment asset of its own.
LEATHER = [{"dyeable": {"color_when_undyed": -6265536}, "texture": "minecraft:leather"},
           {"texture": "minecraft:leather_overlay"}]


def gliding_files():
    """One <asset>_gliding per chestplate asset: the same chestplate plus its wings, worn only while gliding
    (content/runes/GlidingWings). Reads the equipment files already written, so it runs after armor_files."""
    folder = os.path.join(PACK, 'equipment')
    chests = {'leather': LEATHER}
    for name in sorted(os.listdir(folder)):
        key = name[:-len('.json')]
        if not key.endswith('_gliding'):
            with open(os.path.join(folder, name)) as f:
                chests[key] = json.load(f)['layers']['humanoid']
    out = []
    for key, humanoid in chests.items():
        wings = 'rune:icarus' if key == 'icarus' else 'rune:elytra_rune'
        write_json(os.path.join(folder, key + '_gliding.json'),
                   {"layers": {"humanoid": humanoid, "wings": [{"texture": wings}]}})
        out.append('assets/rune/equipment/%s_gliding.json' % key)
    return out


def fishing_files():
    """Fishing (docs/jobs/fishing.md): fish, Finds and junk are flat items. A rod has 2 textures (<id> = line in,
    <id>_cast = line out) and an item definition that swaps them like the vanilla fishing rod. Leviathan is animated."""
    out = []
    for name in fish.ORDER:
        out += item_files(name, fish.draw(name), 'minecraft:item/generated')
    for name in fishing_items.ITEMS:
        out += item_files(name, fishing_items.draw(name), 'minecraft:item/generated')
    for gen in (rods, rods_other, rods_top):
        for key in gen.RODS:
            for name in (key, key + '_cast'):
                texture = os.path.join(PACK, 'textures', 'item', name + '.png')
                out.append('assets/rune/textures/item/%s.png' % name)
                if key == 'leviathan':   # the Relic: a 6-frame strip + .mcmeta
                    gen.strip(name).save(texture)
                    with open(texture + '.mcmeta', 'w') as f:
                        f.write(gen.MCMETA + '\n')
                    out.append('assets/rune/textures/item/%s.png.mcmeta' % name)
                else:
                    gen.draw(name).save(texture)
                write_json(os.path.join(PACK, 'models', 'item', name + '.json'),
                           {"parent": "minecraft:item/handheld_rod", "textures": {"layer0": "rune:item/" + name}})
                out.append('assets/rune/models/item/%s.json' % name)
            write_json(os.path.join(PACK, 'items', key + '.json'), {"model": {
                "type": "minecraft:condition", "property": "minecraft:fishing_rod/cast",
                "on_false": {"type": "minecraft:model", "model": "rune:item/" + key},
                "on_true": {"type": "minecraft:model", "model": "rune:item/%s_cast" % key}}})
            out.append('assets/rune/items/%s.json' % key)
    return out


ARMOR_LINES = {'bulwark': bulwark, 'gale': gale, 'storm': storm, 'verdant': verdant}


def armor_files():
    """The four armor lines: per Rarity, one equipment asset rune:<line>_<rarity> (worn layers
    humanoid + humanoid_leggings) and one 16x16 item per piece <line>_<rarity>_<piece>."""
    lines = []
    for line, gen in ARMOR_LINES.items():
        for rarity in bulwark.RARITY_ORDER:
            key = '%s_%s' % (line, rarity)
            layers = gen.build(rarity)
            for layer, img in (('humanoid', layers['outer']), ('humanoid_leggings', layers['inner'])):
                img.save(os.path.join(PACK, 'textures', 'entity', 'equipment', layer, key + '.png'))
                lines.append('assets/rune/textures/entity/equipment/%s/%s.png' % (layer, key))
            write_json(os.path.join(PACK, 'equipment', key + '.json'),
                       {"layers": {"humanoid": [{"texture": "rune:" + key}],
                                   "humanoid_leggings": [{"texture": "rune:" + key}]}})
            lines.append('assets/rune/equipment/%s.json' % key)
            for piece in bulwark.PIECES:
                lines += item_files('%s_%s' % (key, piece), gen.icon(rarity, piece), 'minecraft:item/generated')
    return lines


def main():
    if sys.argv[1:] == ['blueprints']:   # only the Blueprints (no vanilla assets needed)
        lines = blueprint_files()
        print('%d files written' % len(lines))
        return
    if sys.argv[1:] == ['armor']:   # only the armor lines (no vanilla assets needed)
        for d in ('textures/item', 'items', 'models/item', 'equipment',
                  'textures/entity/equipment/humanoid', 'textures/entity/equipment/humanoid_leggings'):
            os.makedirs(os.path.join(PACK, d), exist_ok=True)
        lines = armor_files()
        print('%d files written' % len(lines))
        return
    if sys.argv[1:] == ['weapons']:   # only the swords, daggers, bows, crossbows and Runes
        for d in ('textures/item', 'items', 'models/item'):
            os.makedirs(os.path.join(PACK, d), exist_ok=True)
        lines = weapon_files() + rune_files()
        print('%d files written' % len(lines))
        return
    if sys.argv[1:] == ['wands']:   # only the wands (no vanilla assets needed)
        for d in ('textures/item', 'items', 'models/item'):
            os.makedirs(os.path.join(PACK, d), exist_ok=True)
        lines = wand_files()
        print('%d files written' % len(lines))
        return
    if sys.argv[1:] == ['fishing']:   # only Fishing (and the Job icons font)
        for d in ('textures/item', 'items', 'models/item'):
            os.makedirs(os.path.join(PACK, d), exist_ok=True)
        lines = fishing_files() + rune_files(only=runes.FISHING) + icon_files()
        print('%d files written' % len(lines))
        return
    if sys.argv[1:] == ['cursed']:   # only the Cursed tier and the 3 logos made with it (v3 cursed.py)
        lines = cursed_tier_files() + rune_files(only=cursed.ORDER) + icon_files() + cursed_reel_files()
        print('%d files written' % len(lines))
        return
    if sys.argv[1:] in (['agility'], ['menus']):
        for d in ('textures/item', 'items', 'models/item', 'equipment'):
            os.makedirs(os.path.join(PACK, d), exist_ok=True)
        lines = agility_files() if sys.argv[1] == 'agility' else menu_files()
        print('%d files written' % len(lines))
        return
    if sys.argv[1:] == ['blocks']:   # only the Custom Blocks
        lines = block_files()
        print('%d files written' % len(lines))
        return
    for d in ('textures/item', 'items', 'models/item', 'textures/gui', 'equipment',
              'textures/entity/equipment/humanoid', 'textures/entity/equipment/humanoid_leggings'):
        os.makedirs(os.path.join(PACK, d), exist_ok=True)
    lines = []
    # tools (handheld)
    for kind, specs in (('pickaxe', tools.PICKAXES), ('axe', tools.AXES), ('shovel', tools.SHOVELS), ('hoe', tools.HOES)):
        for spec in specs:
            still = tools.build(kind, spec)
            lines += item_files(spec[0], still.im, 'minecraft:item/handheld')
            anim = relic_animations.frames_for(spec[0], still)   # Relics: strip + .mcmeta over the still
            if anim:
                lines += save_frames(anim, 'item/' + spec[0], relic_animations.FRAMETIME, interpolate=False)
    # God Emperor of Sand (v3 god_emperor.py): the still item files + the 6-frame glint strip (own animation, not in RELICS)
    lines += item_files(god_emperor.FILE, god_emperor.build().im, 'minecraft:item/handheld')
    lines += save_frames(god_emperor.frames(), 'item/' + god_emperor.FILE, god_emperor.FRAMETIME, interpolate=False)
    # Combat & Archery swords and bows (v3 weapons.py)
    lines += weapon_files()
    lines += wand_files()
    lines += fishing_files()
    # components (generated)
    for key, (disp, rows, k) in components.COMPONENTS.items():
        lines += item_files(key, components.Pix().grid(rows, k).im, 'minecraft:item/generated')
    # Excavation Finds (v3 finds.py)
    for key, draw in finds.FINDS.items():
        lines += item_files(key, draw(), 'minecraft:item/generated')
    # plain Rune items (v3 items.py: Everflow Bucket)
    for key, draw in items.ITEMS.items():
        lines += item_files(key, draw().im, 'minecraft:item/generated')
    # Runes, Rune Caches, Rune Codex (v3 runes.py, caches.py)
    lines += rune_files()
    lines += icon_files()
    lines += menu_files()
    # menu icons (v2 gui.py)
    for key, item in gui.P.items():
        lines += item_files(key, item['img'], 'minecraft:item/generated')
    if os.path.exists(gui.V):
        for name, draw in (('codex_main', gui.codex_main), ('rune_loadout', gui.rune_loadout)):
            draw().save(os.path.join(PACK, 'textures', 'gui', name + '.png'))
            lines.append('assets/rune/textures/gui/%s.png' % name)
    else:
        print('MC_ASSETS not set or generic_54.png missing: menu backgrounds skipped')
    lines += armor_files()
    lines += agility_files()
    lines += block_files()
    lines += blueprint_files()  # last: reads the item textures written above
    print('%d files written' % len(lines))


if __name__ == '__main__':
    main()

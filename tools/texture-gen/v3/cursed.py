"""Cursed textures. PLACEHOLDERS until the design ticket: existing textures recoloured dark red.

Needs no vanilla assets: it only reads PNGs already in the resource pack.

    python3 tools/texture-gen/v3/cursed.py
"""
import json
import os
from PIL import Image

PACK = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..',
                    'src', 'main', 'resources', 'pack', 'assets', 'rune')
TEX = os.path.join(PACK, 'textures')

# dark -> light; the middle one is the name colour (vanilla dark red, AA0000)
RAMP = [(14, 0, 2), (52, 4, 8), (110, 6, 10), (170, 0, 0), (222, 48, 40), (255, 140, 120)]


def recolour(im, gamma=1.0):
    """Each pixel's brightness picked on the ramp; a gamma under 1 lifts a very dark source."""
    out = im.convert('RGBA').copy()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = out.getpixel((x, y))
            if a:
                at = ((0.3 * r + 0.59 * g + 0.11 * b) / 255) ** gamma * (len(RAMP) - 1)
                i = min(int(at), len(RAMP) - 2)
                mix = at - i
                c = tuple(round(RAMP[i][k] * (1 - mix) + RAMP[i + 1][k] * mix) for k in range(3))
                out.putpixel((x, y), c + (a,))
    return out


def load(rel):
    return Image.open(os.path.join(TEX, rel)).convert('RGBA')


def rune_base():
    return recolour(load('item/rune/base/common.png').crop((0, 0, 16, 16)))


def cache():
    return recolour(load('item/rune_cache_epic.png').crop((0, 0, 16, 16)), 0.6)


def reel_cache():
    return cache().resize((32, 32), Image.NEAREST)


def reel_glow():
    return recolour(load('gui/menu/reel_glow_legendary.png'))


def gem():
    """The 8x8 Rarity icon: the Epic cell of the strip, recoloured."""
    return recolour(load('font/rarity.png').crop((24, 0, 32, 8)))


def write_json(rel, data):
    with open(os.path.join(PACK, rel), 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def export():
    rune_base().save(os.path.join(TEX, 'item/rune/base/cursed.png'))
    cache().save(os.path.join(TEX, 'item/rune_cache_cursed.png'))
    reel_cache().save(os.path.join(TEX, 'gui/menu/reel_cache_cursed.png'))
    reel_glow().save(os.path.join(TEX, 'gui/menu/reel_glow_cursed.png'))
    gem().save(os.path.join(TEX, 'font/rarity_cursed.png'))
    write_json('items/rune_cache_cursed.json',
               {"model": {"type": "minecraft:model", "model": "rune:item/rune_cache_cursed"}})
    write_json('models/item/rune_cache_cursed.json',
               {"parent": "minecraft:item/generated", "textures": {"layer0": "rune:item/rune_cache_cursed"}})
    # The hidden test Rune: the Cursed stone, a borrowed logo, its Rank numeral (gold at the Max Rank, II).
    models = []
    for rank, numeral in ((1, '1'), (2, '2_max')):
        name = 'test_cursed_%d' % rank
        write_json('models/item/rune/%s.json' % name, {"parent": "minecraft:item/generated", "textures": {
            "layer0": "rune:item/rune/base/cursed",
            "layer1": "rune:item/rune/logo/wither",
            "layer2": "rune:item/rune/rank/" + numeral}})
        models.append({"type": "minecraft:model", "model": "rune:item/rune/" + name})
    write_json('items/test_cursed.json', {"model": {
        "type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": 0,
        "entries": [{"threshold": 2, "model": models[1]}], "fallback": models[0]}})


if __name__ == '__main__':
    export()

"""Blueprint textures (docs/art-direction.md, "Blueprint").

A Blueprint is two layers on one minecraft:item/generated model, both 16x16:
  layer0  item/blueprint/paper.png       the parchment sheet: curled corner, gold wax seal (Legendary)
  layer1  item/blueprint/ink/<id>.png    an ink drawing of the item it unlocks

The ink is built from the item's own exported texture (pack textures/item/<id>.png), so a Blueprint never needs
hand-drawn art: add the item id to BLUEPRINTS and re-export. The item's outline (pixels next to transparency)
= dark ink, its darker pixels (below 80% of its median brightness) = light ink, the rest = bare paper. The plain paper (no ink) is the fallback for a Blueprint with no drawing.
"""
import os
from pix import Pix, hx, lum

# Own ramps (no vanilla template needed: a Blueprint only reads exported Rune textures)
PARCHMENT = [hx(h) for h in ('9c8657', 'c2ad7c', 'dfcfa3', 'f2e8c9')]  # same as the Quests menu
INK = [hx(h) for h in ('1b1630', '2b2450', '524893', '7a70b8')]      # Codex indigo, as ink

PACK_TEXTURES = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', '..', 'src', 'main', 'resources',
                                             'pack', 'assets', 'rune', 'textures', 'item'))

# Item ids that get a Blueprint drawing (= Blueprint id = recipe id). One line per Blueprint.
BLUEPRINTS = [
    'briseroc',  # Briseroc (Mining 22 milestone)
    'elder_axe',  # Elder Axe (Woodcutting 22 milestone)
    'heart_of_the_mountain',  # Heart of the Mountain (Mining 30 milestone)
    'elders_bark',  # Elder's Bark (Woodcutting 30 milestone)
    'crown_of_the_depths',  # Crown of the Depths (Ancient City chests)
    'stags_hooves',  # Stag's Hooves (Woodland Mansion chests)
    'roots_of_the_world',  # Roots of the World (Mining Quest reward)
    'treetop_stride',  # Treetop Stride (Woodcutting Quest reward)
    'step_of_the_chasm',  # Step of the Chasm (Trial Chambers Ominous Vault)
    'crown_of_the_grove',  # Crown of the Grove (Abandoned Camp hidden chest)
    'telluric_spade',  # Telluric Spade (Excavation Legendary Shovel)
    'eldorado_shovel',  # Eldorado Shovel (Excavation Legendary Shovel)
    'crown_of_the_deep_earth',  # Crown of the Deep Earth (desert pyramid)
    'heart_of_the_earth',  # Heart of the Earth (Excavation 30 milestone)
    'dune_stride',  # Dune Stride (Excavation Quest reward)
    'sand_step',  # Sand Step (ocean ruin)
    'horn_of_plenty',  # Horn of Plenty (Farming 22 milestone)
    'crown_of_plenty',  # Crown of Plenty (village chests)
    'mantle_of_the_harvest',  # Mantle of the Harvest (Farming 30 milestone)
    'meadow_stride',  # Meadow Stride (Farming Quest reward)
    'furrow_step',  # Furrow Step (pillager outpost chests)
]

# -- Paper: P paper, L light (highlight), e edge, c curl (back of the paper), s shadow under the curl,
#    G/g/o gold seal (light / mid / dark), . transparent
PAPER = [
    '.eeeeeeeeeeeeee.',
    'eLLLLLLLLLLLLLPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPPe',
    'eLPPPPPPPPPPPPse',
    'eLPPPPPPPPPPPscc',
    'eLPPPPPPPPPPsccc',
    'ePPPPPPPPPPsccc.',
    '.eeeeeeeeeeecc..',
]
SEAL = {(1, 12): 'g', (2, 12): 'G', (1, 13): 'o', (2, 13): 'g', (0, 12): 'o', (0, 13): 'o', (1, 14): 'o', (2, 14): 'o',
        (3, 13): 'o', (3, 12): 'o', (1, 11): 'o', (2, 11): 'o'}
# pixels the ink never covers: the seal and the curled corner
KEEP_CLEAR = set(SEAL) | {(x, y) for y, row in enumerate(PAPER) for x, ch in enumerate(row) if ch in 'cs.'}


def paper():
    par, gold = PARCHMENT, [hx(h) for h in ('7a4e00', 'cc8800', 'ffaa00', 'ffd966')]
    key = {'P': par[2], 'L': par[3], 'e': par[0], 'c': par[1], 's': par[0]}
    p = Pix().grid(PAPER, key)
    for (x, y), ch in SEAL.items():
        p.set(x, y, {'G': gold[3], 'g': gold[2], 'o': gold[1]}[ch])
    return p


def ink(item_id, src=None):
    """The ink drawing of an item, from its exported 16x16 texture (first frame)."""
    im = Pix(img=(src or Pix.load(os.path.join(PACK_TEXTURES, item_id + '.png'))).im.crop((0, 0, 16, 16)))
    dark, light = INK[1], INK[3]
    solid = {(x, y): c for x, y, c in im.pixels() if c[3] > 0}
    shades = sorted(lum(c) for c in solid.values())
    median = shades[len(shades) // 2] if shades else 0
    out = Pix()
    for (x, y), c in solid.items():
        if (x, y) in KEEP_CLEAR:
            continue
        edge = any((x + dx, y + dy) not in solid for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if edge:
            out.set(x, y, dark)
        elif lum(c) < median * 0.8:
            out.set(x, y, light)
    return out


if __name__ == '__main__':
    from pix import OUT
    os.makedirs(os.path.join(OUT, 'blueprints'), exist_ok=True)
    paper().save(os.path.join(OUT, 'blueprints', 'paper.png'))
    for bid in BLUEPRINTS:
        ink(bid).save(os.path.join(OUT, 'blueprints', bid + '.png'))

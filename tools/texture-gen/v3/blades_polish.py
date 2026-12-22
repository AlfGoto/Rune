"""Final look of the swords and daggers (validated by Alfred, 2026-12-22): a light polish on top of batch 1 and 2.

Sources: the 7 crafted swords come from weapons.py (vanilla `iron_sword` template); the 4 daggers, Wither Blade and
Oblivion start from the validated batch 2 PNGs in `blades_base/`. Each function below edits a few pixels: the shapes
stay the same. Relic strips: the same edits on each of the 6 frames, the animated pixels keep their animation.
Exported by `export_all.py weapons`; `python3 blades_polish.py <outdir>` writes loose PNGs."""
import os, sys
from PIL import Image
from pix import hx
import weapons

BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'blades_base')
RAW = weapons.build_all()
LINE = [(8, 7), (9, 6), (10, 5), (11, 4), (12, 3), (13, 2)]      # the blade's middle line, guard to tip


def load(n):
    if n in RAW:
        return RAW[n].im.copy()
    return Image.open(os.path.join(BASE, n + '.png')).convert('RGBA')


def px(im, colour, *pts):
    for x, y in pts:
        im.putpixel((x, y), hx(colour))


def line(im, *cols):
    for p, c in zip(LINE, cols):
        px(im, c, p)


def swap(im, m):
    m = {hx(k): hx(v) for k, v in m.items()}
    for y in range(im.height):
        for x in range(im.width):
            c = im.getpixel((x, y))
            if c in m:
                im.putpixel((x, y), m[c])


def side(im, d, *cols):
    """recolour one blade line beside the middle one (d = -1 lit side, +1 shadow side), guard to tip"""
    pts = [(x, 15 - x + d) for x in range(8 if d < 0 else 9, 15)]
    pts = [p for p in pts if 0 <= p[1] and im.getpixel(p)[3]]
    for i, p in enumerate(pts):
        px(im, cols[min(i, len(cols) - 1)], p)


def flint_sword(im):      # the blade no longer melts into the slot: dark stone, two bright chipped facets
    side(im, -1, '8d8c8c', '6a6969', '6a6969', 'b4b3b3', '6a6969', '8d8c8c', 'b4b3b3')
    line(im, '4b4a4a', '6a6969', '4b4a4a', '4b4a4a', '6a6969', '8d8c8c')
    side(im, 1, '343333', '343333', '4b4a4a', '343333', '343333', '4b4a4a')


def bone_sword(im):       # vanilla bone shading and a small crack
    side(im, -1, 'fbf8ea')
    line(im, 'e2ddc8', 'e2ddc8', 'fbf8ea', 'e2ddc8', 'e2ddc8', 'fbf8ea')
    side(im, 1, 'bdb69a', 'c9c3aa', 'bdb69a', 'c9c3aa', 'bdb69a', 'c9c3aa')
    px(im, '98917a', (11, 4), (10, 4))


def ironbound_sword(im):  # one even groove down the blade
    side(im, -1, 'ffffff')
    line(im, 'a6a6a6', 'a6a6a6', 'a6a6a6', 'a6a6a6', 'a6a6a6', 'd8d8d8')
    side(im, 1, 'd8d8d8')


def tempered_blade(im):   # one clean light line
    side(im, -1, 'c9fff6', 'c9fff6', 'c9fff6', 'c9fff6', 'c9fff6', 'ffffff')
    line(im, '4aedd9', '4aedd9', '4aedd9', '4aedd9', '4aedd9', 'c9fff6')
    side(im, 1, '20a091', '20a091', '20a091', '20a091', '2cc3b2')
    px(im, 'c9fff6', (6, 9))


def blaze_sword(im):      # hot at the guard, cooling to orange at the tip (was yellow noise)
    side(im, -1, 'fff6b0', 'fff6b0', 'fff08a', 'ffe45a', 'ffd23a', 'ffc02c')
    line(im, 'ffe45a', 'ffd23a', 'ffc02c', 'ffa81e', 'ff9416', 'ff8410')
    side(im, 1, 'f59a1c', 'f08a14', 'e8780c', 'd96408', 'c95405')


def obsidian_blade(im):   # a lit edge, one solid crying line, and a grip you can see
    for x in range(7, 13):
        px(im, '3d2d5c', (x, 13 - x))
    side(im, -1, '251a3c')
    line(im, 'b45cff', '8a24e8', '8a24e8', 'b45cff', '8a24e8', 'd6a0ff')
    side(im, 1, '150e24')
    px(im, 'b45cff', (6, 9))
    px(im, '6f6568', (2, 13), (3, 12), (1, 14)); px(im, '554b4e', (3, 11), (4, 11), (2, 12))


def kingsblade(im):       # a full gold line, steel shading, red grip
    line(im, 'fee048', 'fee048', 'fee048', 'f5cc27', 'f5cc27', 'fee048')
    side(im, 1, 'c98f14', 'c98f14', 'c98f14', 'c98f14', 'aab2bd', 'd8dde3')
    px(im, 'e0303f', (6, 9)); px(im, '9c1c22', (6, 10))
    px(im, 'c2323a', (3, 12), (3, 11)); px(im, '8a1c24', (4, 11))


def wither_blade(im):     # a clearer skull
    px(im, '9a9a9a', (4, 8), (6, 8)); px(im, 'c4c4c4', (5, 8)); px(im, '7d7d7d', (4, 9), (6, 9), (5, 10))


def oblivion(im):         # the line goes from Wither purple to Warden cyan (was dotted); the pulse is kept
    wither_blade(im)
    pts = [p for p in ((x, 15 - x) for x in range(7, 15)) if OBL0.getpixel(p)[:3] in ((127, 219, 224), (122, 58, 160))]
    for p, c in zip(pts, ('8a45b4', '9a5ac8', '7f7fd0', '6ab0dc', '7fdbe0', 'a8f0f2')):
        old, now, new = OBL0.getpixel(p), im.getpixel(p), hx(c)
        k = sum(now[:3]) / sum(old[:3])
        im.putpixel(p, tuple(min(255, int(v * k)) for v in new[:3]) + (255,))


def flint_knife(im):      # same stone as the Flint Sword, cleaner string
    swap(im, {'454444': '5a5959', '6a6969': '7d7c7c', '9a9a9a': 'b4b3b3'})


def fang_dagger(im):      # spider eyes on the guard, venom at the tip
    px(im, 'f03a2e', (5, 8)); px(im, 'a01a1a', (6, 9))
    px(im, '7ac05a', (12, 3)); px(im, 'b4d890', (11, 4))


def shadow_dagger(im):    # the ridge turns violet so the dark blade reads at 16 px
    swap(im, {'5a5a84': '8f6be0', '2e2e48': '3f3f63', '1c1c2e': '26263d'})


def phantom_dagger(im):   # brighter membrane
    swap(im, {'b9cad8': 'd3e2f0', '7f93a8': '8aa4c6', '4a5c6e': '465c7c'})
    px(im, 'a8f07a', (5, 9))


def close_tip(im):
    """the outline goes all the way round the tip (Alfred, 2026-12-22: without it the sword looks cut)"""
    left, right = im.getpixel((10, 2)), im.getpixel((14, 3))      # the blade's own outline colours
    if not left[3]:
        left = im.getpixel((11, 2))
    for p in ((12, 0), (13, 0), (14, 0), (15, 0)):
        if im.getpixel(p)[3]:
            im.putpixel(p, left)
    for p in ((15, 1), (15, 2)):
        im.putpixel(p, right)


OBL0 = load('oblivion').crop((0, 0, 16, 16))
EDITS = [flint_sword, ironbound_sword, tempered_blade, obsidian_blade, kingsblade, bone_sword, blaze_sword,
         wither_blade, oblivion, flint_knife, fang_dagger, shadow_dagger, phantom_dagger]


def build():
    out = {}
    for f in EDITS:
        src = load(f.__name__)
        res = Image.new('RGBA', src.size)
        for y in range(0, src.height, 16):
            fr = src.crop((0, y, 16, y + 16))
            f(fr)
            if f in EDITS[:9]:      # the swords
                close_tip(fr)
            res.paste(fr, (0, y))
        out[f.__name__] = res
    return out


if __name__ == '__main__':
    for k, im in build().items():
        im.save(os.path.join(sys.argv[1], k + '.png'))

"""God Emperor of Sand (shovel Relic): a sandworm's round mouth on the blade, a worm-segment handle, a spice pommel.

Ported pixel for pixel from the validated Claude Design canvas (issue #653). It recolours the vanilla iron_shovel
(blade -> sand ramp, handle -> worm segments), then adds the mouth, the collar and the pommel.
Animation: 6 frames, a spice glint runs around the mouth. `build()` is the still, `frames()` the strip.
"""
from pix import Pix, item, hx

FILE = 'god_emperor_of_sand'
FRAMES = 6
FRAMETIME = 5

OUT = hx('2a1a0e')
SAND = [hx('a8803e'), hx('d9b56a'), hx('f2dca0'), hx('fff4d6')]   # dark .. light
SEG = [hx('3e2c1a'), hx('7a5a34'), hx('b08a56')]
TOOTH, THROAT, THROAT_RIM, SPICE, SPICE_DARK = hx('fff4d6'), hx('3a1c10'), hx('6e3418'), hx('ff9a3c'), hx('d4621e')
GLINT = [(12, 3), (13, 4), (14, 5), (13, 6), (11, 6), (10, 5)]   # one spice pixel per frame, around the mouth


def _lum(p):
    return (p[0] * 299 + p[1] * 587 + p[2] * 114) / 1000


def build(glint=None):
    v = item('iron_shovel')
    im = Pix()
    for y in range(16):
        for x in range(16):
            p = v.getpixel((x, y))
            if p[3] == 0:
                continue
            L = _lum(p)
            blade = (x >= 8 and y <= 8) or (x, y) == (7, 8)
            if L < 45:
                im.set(x, y, OUT)
            elif blade:
                i = 0 if L < 110 else 1 if L < 170 else 2 if L < 225 else 3
                im.set(x, y, SAND[i])
            else:  # worm-body handle: a dark ring every third pixel along the diagonal
                im.set(x, y, SEG[0] if (x + y) % 3 == 0 else (SEG[2] if L > 110 else SEG[1]))
    # the mouth: teeth ring around a dark spice throat
    for q in [(11, 4), (13, 4), (10, 5), (14, 5), (11, 6), (13, 6), (12, 3)]:
        im.set(*q, TOOTH)
    for q in [(12, 4), (11, 5), (13, 5), (12, 6)]:
        im.set(*q, THROAT_RIM)
    im.set(12, 5, THROAT)
    # spice pommel and collar
    for q, c in [((3, 13), SPICE), ((2, 14), SPICE_DARK), ((3, 14), SPICE_DARK)]:
        if im.get(*q)[3]:
            im.set(*q, c)
    for q in [(7, 8), (8, 8), (9, 8)]:
        if im.get(*q)[3]:
            im.set(*q, SPICE if q != (9, 8) else SPICE_DARK)
    if glint:
        im.set(*glint, SPICE)
    return im


def frames():
    return [build(g) for g in GLINT]

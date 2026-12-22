"""Combat & Archery crossbows (validated by Alfred, 2026-12-22): the 6 vanilla 26.x frames, recoloured by part
(limbs, stock, butt, stirrup, string) plus the Repeater's redstone magazine. Exported by
`export_all.py weapons`; `python3 crossbows.py <outdir>` writes loose PNGs."""
import os, sys
from pix import Pix, item, hx

P = {k: [hx(c) for c in v.split()] for k, v in {
    'spruce': '24160a 4a2f17 5c3a1d 7a5230 8d6239',
    'dkoak':  '140d06 2f1d0c 40280f 5a3a18 755022',
    'obsid':  '08050e 1a112b 2b1d47 453070 6b4fa3',
    'iron':   '3a3a3a 6b6b6b 969696 d8d8d8 ffffff',
    'gold':   '571e00 b26411 e9b115 fdf55f fffbc4',
    'nether': '0f0c0d 2c2729 443c3e 5f5556 837779',
    'quartz': '5a5a66 a3a3b0 d3d3dc f1f1f6 ffffff',
    'aqua':   '0b4a48 128a82 2ccfc0 7af5e6 e8fffc',
    'cry':    '2a0a5c 5a16b0 8b2bff b878ff ecd6ff',
    'red':    '3f0606 7d0f0f c01a1a f03a2e ff9a8a',
}.items()}


XB = ['crossbow_standby', 'crossbow_pulling_0', 'crossbow_pulling_1', 'crossbow_pulling_2', 'crossbow_arrow',
      'crossbow_firework']
XF = ['', '_pulling_0', '_pulling_1', '_pulling_2', '_arrow', '_firework']
WOODI = {'1f1206': 0, '2a1a09': 0, '36200b': 1, '3b240d': 1, '482b10': 2, '4d2e11': 2, '6d4218': 3, '90581f': 3,
         'b5732f': 4}
METAL = {'444444': 1, '6d6d6d': 2, '969696': 3, '979797': 3}


def crossbow(frame, limb, stock, string=None, tips=None, butt=None, stirrup=None):
    p = Pix(img=item(frame))
    for x, y, c in list(p.pixels()):
        k = '%02x%02x%02x' % c[:3]
        if k in WOODI:
            i = WOODI[k]
            if x <= 4 or y <= 4:                                       # the limbs (prod)
                tip = tips and (x >= 12 or y >= 12)
                p.set(x, y, P[tips if tip else limb][i])
            else:
                end = butt and x + y >= 25
                p.set(x, y, P[butt if end else stock][i])
        elif k in METAL:
            i = METAL[k]
            if (x, y) in ((3, 2), (4, 2), (2, 3), (2, 4), (3, 5), (5, 3)) and frame not in XB[4:]:
                p.set(x, y, P[stirrup or 'iron'][i])
            elif string:
                p.set(x, y, P[string][i])
    return p


def iron_crossbow(i):
    p = crossbow(XB[i], 'iron', 'spruce', tips=None, butt='iron')
    return p


def put(p, r, i, *pts):
    for q in pts:
        p.set(*q, P[r][i])


def repeater(i):
    p = crossbow(XB[i], 'nether', 'dkoak', tips='gold', butt='gold', stirrup='gold')
    # redstone magazine riding on the stock, gold corners
    if i < 4:
        put(p, 'gold', 3, (9, 7), (7, 9)); put(p, 'gold', 1, (11, 9), (9, 11))
        put(p, 'red', 3, (8, 8), (9, 8), (8, 9)); put(p, 'red', 4, (8, 8))
        put(p, 'red', 2, (9, 9), (10, 9), (9, 10), (10, 8), (8, 10)); put(p, 'red', 1, (10, 10))
    else:
        put(p, 'red', 3, (11, 9), (9, 11)); put(p, 'red', 2, (12, 10), (10, 12))
    put(p, 'aqua', 3, (5, 5)) if i < 4 else None
    if i == 4:      # three bolts ready
        put(p, 'quartz', 4, (5, 1), (1, 5)); put(p, 'quartz', 2, (6, 2), (2, 6))
    return p


def siege_crossbow(i):
    p = crossbow(XB[i], 'nether', 'obsid', tips='cry', butt='nether', stirrup='nether', string='cry')
    return p


XBOWS = {f.__name__: f for f in (iron_crossbow, repeater, siege_crossbow)}


def build():
    return {k + s: f(i) for k, f in XBOWS.items() for i, s in enumerate(XF)}


if __name__ == '__main__':
    for k, p in build().items():
        p.save(os.path.join(sys.argv[1], k + '.png'))

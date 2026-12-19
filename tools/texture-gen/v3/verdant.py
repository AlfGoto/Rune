"""Verdant armor line (Rune 1.1, design ticket #628): worn layers + item icons.
The survival line: organic and rounded. A bark helm under a crown of leaves, a bark breastplate
with a vine across it, leaf pauldrons and a leaf skirt, a vine around the bare arm, antlers from Rare.
Same engine and map format as bulwark.py (MATERIAL | SHADE).
  P bark, Q leaves, T vine, R flower / berry, A antler, S hemp cloth, l rope, k black

    python3 verdant.py <out dir>
"""
from PIL import Image
import gale
from bulwark import Face, fill, paint, ramp, RAMPS, ICON_RAMPS, SLOT_OF, RARITY_ORDER, PIECES

RAMPS.update({
    'bark':   ramp('2e2114', '47341f', '63482b', '80603a', '9c7a4c', 'b89662'),
    'birch':  ramp('5a5546', '7e7965', 'a39e88', 'c4bfa9', 'e0dcc9', 'f5f2e6'),
    'leaf':   ramp('1c3a16', '2c5a1f', '3f7b2a', '569c38', '78bb50', 'a3d878'),
    'cherry': ramp('6b2a4a', '963d68', 'c05a8c', 'e184b0', 'f4b0cf', 'fde0ee'),
    'berry':  ramp('4a0f14', '7a1a1f', 'a8262a', 'd03a38', 'ea6a5c', 'f8a898'),
    'hemp':   ramp('1f1c14', '2f2a1e', '423b2a', '574e38', '6e6449', '887d5e'),
})
for _n in ('bark', 'birch', 'leaf', 'cherry', 'berry', 'hemp'):
    _r = RAMPS[_n]
    ICON_RAMPS[_n] = [tuple(int(c * 0.6) for c in _r[0][:3]) + (255,), _r[0], _r[1], _r[2], _r[3], _r[4], _r[5]]

def helm(antlers=False):
    hR = Face('''
        PPPPPPPP | 34444433
        PPPPPPPP | 33443433
        PPPPPPPP | 23342333
        PPPPPPPQ | 23332334
        PPPPPPQ. | 2233234.
        PPPPPQ.. | 122324..
        PPPPPQ.. | 122234..
        .PPPQ... | .1223...''')
    hF = Face('''
        PPPPPPPP | 34444443
        PPPPPPPP | 33434332
        QQQQQQQQ | 45454544
        Q......Q | 4......3
        ........ | ........
        ........ | ........
        ........ | ........
        ........ | ........''')
    hB = Face('''
        PPPPPPPP | 34434443
        PPPPPPPP | 33424342
        PPPPPPPP | 23424332
        PPPPPPPP | 23324332
        PPPPPPPP | 22324322
        PPPPPPPP | 12323221
        PPPPPPPP | 12223221
        .PPPPPP. | .122221.''')
    top = Face(mat=['PPPPPPPP'] * 8, shade=['23434432', '34434443', '34424343', '34434443', '34424343', '34434443', '34434443', '33434433'])
    def side():
        return Face(mat=['Q.Q.Q.Q.', 'QQRQQQQQ', '.....QQQ'] + ['........'] * 5, shade=['4.4.4.5.', '34544344', '.....434'] + ['........'] * 5)
    tR, tL = side(), side()
    tF = Face(mat=['Q.Q..Q.Q', 'QQRQQRQQ', 'QQQQQQQQ'] + ['........'] * 5, shade=['5.4..4.5', '44545544', '34343433'] + ['........'] * 5)
    tB = Face(mat=['Q.Q..Q.Q', 'QQQRQQQQ'] + ['........'] * 6, shade=['4.4..4.4', '33353433'] + ['........'] * 6)
    if antlers:
        for f in (tR, tL):
            f.put(2, 0, 'A', '5'); f.put(5, 0, 'A', '5'); f.put(3, 1, 'A', '4'); f.put(5, 1, 'A', '4')
            f.put(4, 2, 'A', '4'); f.put(5, 3, 'A', '3')
    return [(0, 8, hR + hF + hR.mirror() + hB), (8, 0, top), (32, 8, tR + tF + tL.mirror() + tB)]

def outfit(head):
    bR = Face('''
        .... | ....
        .... | ....
        .... | ....
        SSSS | 2222
        SSSS | 2222
        SSSS | 2222
        SSSS | 2222
        llll | 3333
        QQQQ | 4545
        QQQQ | 3434
        .Q.Q | .3.3
        .... | ....''')
    bF = Face('''
        QQQ..QQQ | 454..454
        QPPPPPPQ | 43444434
        PPPPPPTP | 34434353
        PPPPRTQP | 34435543
        SPPQTPPS | 23445332
        SPPTPPPS | 23353322
        SPTQPPPS | 22543221
        lTllllll | 35333333
        QQQQQQQQ | 45454544
        QQQQQQQQ | 34343433
        .Q.QQ.Q. | .4.34.3.
        ........ | ........''')
    bB = Face('''
        QQQ..QQQ | 454..454
        PPPPPPPP | 43424343
        PPPPPPPP | 34424342
        PPPPPPPP | 34324332
        SPPPPPPS | 23324322
        SPPQPPPS | 23345322
        SPPPQPPS | 22324421
        llllllll | 33333333
        QQQQQQQQ | 45454544
        QQQQQQQQ | 34343433
        .Q.QQ.Q. | .4.34.3.
        ........ | ........''')
    b_top = Face(mat=['QQQ..QQQ'] * 4, shade=['454..454'] * 4)
    arm = Face('''
        QQQQ QQQQ QQQQ QQQQ | 4545 4544 3333 4454
        QQQQ QQQQ .... QQQQ | 5454 4543 .... 3454
        QQQQ QQQ. .... .QQQ | 4343 434. .... .434
        .Q.Q .Q.. .... ..Q. | .4.3 .3.. .... ..3.
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        PPPP PPPP PPPP PPPP | 4443 4433 2222 3344
        PPPP PPPP PPPP PPPP | 3423 3432 2222 2343
        PQPP PPPP PPPP PPPP | 3532 3322 2222 2233
        .... .... .... .... | .... .... .... ....''')
    for y in range(4, 8):                       # a vine winds around the bare arm
        for x in list(range(0, 8)) + list(range(12, 16)):
            if (x + y) % 4 == 1: arm.put(x, y, 'T', '4')
    a_top = Face(mat=['QQQQ'] * 4, shade=['4545', '5454', '4545', '5454'])
    boot = Face('''
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .Q.Q .Q.Q .... .... | .4.4 .4.5 .... ....
        QQQQ QQQQ QQQQ QQQQ | 5454 5454 3333 4545
        PPPP PPPP PPPP PPPP | 4443 4433 2222 3344
        PPPP PPPP PPPP PPPP | 3423 3432 2222 2343
        PPPP PPPP PPPP PPPP | 3332 3332 2222 2332
        PPPP PTPP PPPP PPPP | 2221 2532 1111 1222''')
    sole = fill(4, 4, 'k', 0)
    outer = head + [(16, 20, bR + bF + bR.mirror() + bB), (20, 16, b_top),
                    (40, 20, arm), (44, 16, a_top), (0, 20, boot), (8, 16, sole)]
    waist = Face(mat=['.' * 24] * 7 + ['l' * 24] + ['S' * 24] * 4,
                 shade=['.' * 24] * 7 + ['3' * 24, '3' * 24, '3' * 24, '2' * 24, '2' * 24])
    leg = Face('''
        QQQQ QQQQ SSSS QQQQ | 4545 4544 2222 4454
        QQQQ QQQS SSSS SQQQ | 5454 4542 2222 2454
        QQQQ QQSS SSSS SSQQ | 4343 4322 2222 2234
        SQQS QSSS SSSS SSSQ | 2432 4222 2222 2224
        SSSS SSSS SSSS SSSS | 3332 3322 2222 2233
        SSSS SSSS SSSS SSSS | 3332 3322 2222 2233
        PPPP PPPP SSSS SSPP | 4443 4433 2222 2234
        PQPP PPPP SSSS SSPP | 3532 3432 2222 2223
        SSSS SSSS SSSS SSSS | 3332 3322 2222 2233
        SSSS SSSS SSSS SSSS | 3332 3322 2222 2233
        SSSS SSSS SSSS SSSS | 3332 3322 2222 2233
        SSSS SSSS SSSS SSSS | 2222 2222 1111 2222''')
    for y in range(8, 12):
        for x in list(range(0, 8)) + list(range(12, 16)):
            if (x + y) % 4 == 2: leg.put(x, y, 'T', '4')
    return {'outer': outer, 'inner': [(16, 20, waist), (0, 20, leg)]}

# ------------------------------------------------------------------ rarities: bark -> blossom
def _spec(antlers, P, Q, T, R, A):
    mat = dict(P=P, Q=Q, T=T, R=R, A=A, S='hemp', leather=('hemp', 1), buckle=P)
    name = lambda r: r[0] if isinstance(r, tuple) else r
    icon = dict(bark=name(P), leaf=Q, flower=R, antler=A, out=name(P))
    return dict(layout=lambda: outfit(helm(antlers=antlers)), antlers=antlers, mat=mat, icon=icon)
RARITIES = {
    'common':    _spec(False, 'bark', ('leaf', -1), ('leaf', -2), ('leaf', -1), 'bark'),        # bark and dull moss
    'uncommon':  _spec(False, 'bark', 'leaf', ('leaf', -1), 'berry', 'bark'),                    # fresh leaves, red berries
    'rare':      _spec(True, ('bark', -1), 'leaf', ('leaf', -1), 'cherry', 'birch'),             # dark bark, pink flowers, antlers
    'epic':      _spec(True, 'birch', 'leaf', ('leaf', -1), 'gold', 'birch'),                    # pale birch, gold flowers
    'legendary': _spec(True, 'birch', 'cherry', ('gold', -1), 'gold', ('gold', -1)),             # birch in full blossom, gold antlers
}

def build(rarity):
    spec = RARITIES[rarity]; lay = spec['layout'](); out = {}
    for layer in ('outer', 'inner'):
        img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
        for x, y, face in lay[layer]:
            paint(img, x, y, face, spec['mat'])
        out[layer] = img
    return out

def icon(rarity, piece):
    """Icons reuse the Gale icon shapes for now (same vanilla silhouettes): bark where Gale has
    leather, leaves where it has cloth."""
    spec = RARITIES[rarity]; ic = spec['icon']
    src = {'helmet': gale.ICON_HOOD, 'chestplate': gale.ICON_TUNIC, 'leggings': gale.ICON_TROUSERS, 'boots': gale.ICON_SHOES}[piece]
    face = Face(mat=[''.join(r) for r in src.mat], shade=[''.join(r) for r in src.shade])
    bark, leaf = ic['bark'], ic['leaf']
    mat = dict(P=leaf, Q=bark, T=leaf, F=ic['antler'], R=ic['flower'], leather=('hemp', 1), buckle=ic['flower'], o=ic['out'])
    if piece == 'helmet':
        mat.update(P=bark, T=leaf)
        face.put(4, 6, 'TTTTTTTT', '56565654')                 # crown of leaves
        face.put(6, 6, 'R', '6'); face.put(9, 6, 'R', '6')
        if spec['antlers']: face.put(5, 4, 'F', '6'); face.put(10, 4, 'F', '6')
    if piece == 'chestplate':
        face.put(7, 8, 'R', '6')                                 # a flower on the vine
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = img.load()
    for y in range(16):
        for x in range(16):
            m, s = face.mat[y][x], face.shade[y][x]
            if m == '.': continue
            r = mat['o'] if m == 'k' else mat[SLOT_OF.get(m, m)]
            rname, shift = r if isinstance(r, tuple) else (r, 0)
            if m == 'k' or s == '.': idx = 0
            elif m == 'o': idx = int(s)
            else: idx = max(2, min(6, int(s) + shift))
            px[x, y] = ICON_RAMPS[rname][idx]
    return img

if __name__ == '__main__':
    import os, sys
    dest = sys.argv[1] if len(sys.argv) > 1 else 'out'
    for r in RARITY_ORDER:
        L = build(r)
        for sub in ('entity/equipment/humanoid', 'entity/equipment/humanoid_leggings', 'item'):
            os.makedirs(f'{dest}/{sub}', exist_ok=True)
        L['outer'].save(f'{dest}/entity/equipment/humanoid/verdant_{r}.png')
        L['inner'].save(f'{dest}/entity/equipment/humanoid_leggings/verdant_{r}.png')
        for p in PIECES:
            icon(r, p).save(f'{dest}/item/verdant_{r}_{p}.png')
        print('wrote', r)

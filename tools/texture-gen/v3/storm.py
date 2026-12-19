"""Storm armor line (Rune 1.1, design ticket #624): worn layers + item icons.
The damage line: sharp and aggressive. An open barbute with a spike, a lightning bolt across
the cuirass, small serrated pauldrons, bare upper arms, jagged hems, horns from Rare.
Same engine and map format as bulwark.py (MATERIAL | SHADE).
  P plate, S dark cloth under-layer, T edge / lightning, R rivet, l strap, b buckle, k black

    python3 storm.py <out dir>
"""
from PIL import Image
import bulwark
from bulwark import Face, fill, paint, ramp, RAMPS, ICON_RAMPS, SLOT_OF, RARITY_ORDER, PIECES

RAMPS.update({
    'copper':    ramp('5a2e1c', '8a4a2c', 'b86a3e', 'd98a54', 'f0a970', 'ffd0a0'),
    'oxidized':  ramp('1f4a40', '2f6b5c', '45907a', '63b396', '8fd1b4', 'c0ead4'),
    'darksteel': ramp('15171d', '262a35', '3b4150', '555c6e', '757d91', '9aa2b5'),
    'bolt':      ramp('1c3a7a', '2a5fc0', '4a90f0', '7fc0ff', 'b8e2ff', 'f0fbff'),
    'darkcloth': ramp('17181f', '23252f', '32343f', '444652', '595b68', '72747f'),
})
for _n in ('copper', 'oxidized', 'darksteel', 'bolt', 'darkcloth'):
    _r = RAMPS[_n]
    ICON_RAMPS[_n] = [tuple(int(c * 0.6) for c in _r[0][:3]) + (255,), _r[0], _r[1], _r[2], _r[3], _r[4], _r[5]]

def barbute(horns=False):
    hR = Face('''
        PPPPPPPP | 34444433
        PPPPPPPP | 33444333
        PPPPPPPT | 23333335
        PPPPPPPP | 23333334
        PPPPPPPP | 22333334
        PPPPPPPP | 22233333
        PPPPPPPP | 12223332
        P.PP.PPP | 1.22.222''')
    hF = Face('''
        PPPPPPPP | 34454443
        PPPPPPPP | 33454332
        TTTTTTTT | 55555444
        PPPPPPPP | 34443332
        T......T | 4......3
        PPT..TPP | 345..432
        PPT..TPP | 334..322
        PPT..TPP | 223..221''')
    hB = Face('''
        PPPPPPPP | 34454443
        PPPPPPPP | 33454333
        PPPPPPPP | 23353332
        PPPPPPPP | 23343322
        PPPPPPPP | 22343221
        PPPPPPPP | 22242221
        PPPPPPPP | 12232211
        PP.PP.PP | 11.21.11''')
    top = Face(mat=['PPPPPPPP'] * 8, shade=['23353332', '34453433'] + ['34453443'] * 4 + ['34453433', '33453332'])
    def side():
        return Face(mat=['........'] * 2 + ['.......T'] + ['........'] * 5, shade=['........'] * 2 + ['.......5'] + ['........'] * 5)
    tR, tL = side(), side()
    tF = Face(mat=['...TT...', '...TT...', 'TTTTTTTT'] + ['........'] * 5, shade=['...53...', '...53...', '55555444'] + ['........'] * 5)
    tB = Face(mat=['...TT...'] * 4 + ['........'] * 4, shade=['...53...'] * 4 + ['........'] * 4)
    t_top = Face(mat=['...TT...'] * 8, shade=['...53...'] * 8)
    if horns:               # swept-back horns on both sides
        for f in (tR, tL):
            f.put(0, 0, 'TT', '54'); f.put(1, 1, 'TTT', '554'); f.put(3, 2, 'TTT', '455'); f.put(5, 3, 'TR', '45')
    return [(0, 8, hR + hF + hR.mirror() + hB), (8, 0, top), (32, 8, tR + tF + tL.mirror() + tB), (40, 0, t_top)]

def harness(helm):
    bR = Face('''
        .... | ....
        .... | ....
        .... | ....
        SSSS | 2222
        SSSS | 2222
        SSSS | 2222
        SSSS | 2222
        llll | 3333
        PPPP | 3333
        PPPP | 3333
        P.P. | 2.2.
        .... | ....''')
    bF = Face('''
        PPSSSSPP | 44233244
        PPPPPTPP | 44443543
        PPPPTPPP | 34445332
        PPPTTTPP | 34455532
        SPPPTPPS | 23345322
        SPPTPPPS | 23353322
        SPTPPPPS | 22533221
        lllbblll | 33354333
        PPPPPPPP | 34444443
        PPPPPPPP | 33333332
        PP.PP.PP | 33.33.22
        P..PP..P | 2..22..1''')
    bB = Face('''
        PPSSSSPP | 44233244
        PPPPPPPP | 44453443
        PPPPPPPP | 34453433
        PPPPPPPP | 33453332
        SPPPPPPS | 23353322
        SPPPPPPS | 23343322
        SPPPPPPS | 22343221
        llllllll | 33333333
        PPPPPPPP | 34444443
        PPPPPPPP | 33333332
        PP.PP.PP | 33.33.22
        P..PP..P | 2..22..1''')
    b_top = Face(mat=['PPS..SPP'] * 4, shade=['442..244'] * 4)
    arm = Face('''
        PPPP PPPP PPPP PPPP | 4554 4443 3333 3444
        PPPP PPPP .... PPPP | 4443 4433 .... 3344
        TTTT TTTP .... PTTT | 5554 5543 .... 3455
        T.T. T.T. .... .T.T | 4.4. 4.3. .... .3.4
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        TTTT TTTT SSSS TTTT | 5554 5544 2222 4455
        PPPP PPPP SSSS PPPP | 4443 4433 2222 3344
        PTPP PPPP SSSS PPPP | 3532 3332 2222 2333
        PPPP PPPP SSSS PPPP | 3332 3322 2222 2233
        SSSS SSSS SSSS SSSS | 3332 3322 2222 2233''')
    a_top = Face(mat=['PPPP'] * 4, shade=['3443', '4543', '4443', '3433'])
    boot = Face('''
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        ..T. .TT. .... .... | ..5. .55. .... ....
        TTTT TTTT TTTT TTTT | 5554 5544 3333 4455
        PPPP PPPP PPPP PPPP | 4443 4433 2222 3344
        PPPP PTTP PPPP PPPP | 3332 3553 2222 2333
        SSSS SSSS SSSS SSSS | 2222 2222 1111 2222
        PPPP PPPP PPPP PPPP | 3332 3332 2222 3332
        PPPP TTTT PPPP PPPP | 2322 4554 2222 2221''')
    sole = fill(4, 4, 'k', 0)
    outer = helm + [(16, 20, bR + bF + bR.mirror() + bB), (20, 16, b_top),
                    (40, 20, arm), (44, 16, a_top), (0, 20, boot), (8, 16, sole)]
    waist = Face(mat=['.' * 24] * 7 + ['llll' + 'lllbblll' + 'llll' + 'llllllll'] + ['S' * 24] * 4,
                 shade=['.' * 24] * 7 + ['3333' + '33354333' + '3333' + '33333333', '3' * 24, '3' * 24, '2' * 24, '2' * 24])
    leg = Face('''
        PPPP PPPP SSSS PPPP | 4443 4433 2222 3344
        PPPP PPPP SSSS PPPP | 4433 4433 2222 3344
        PPPP PPPP SSSS PPPP | 3333 3332 2222 2333
        TTTT TTTT SSSS TTTT | 5554 5544 2222 4455
        TSTS TSTS SSSS STST | 4242 4232 2222 2324
        SSSS SSSS SSSS SSSS | 2222 2222 1111 2222
        PPPP PPPP SSSS SSPP | 4543 4543 2222 2234
        PPPP PPPP SSSS SSPP | 3432 3432 2222 2223
        SPPS SPPS SSSS SSSS | 2322 2322 2222 2222
        SSSS SSSS SSSS SSSS | 3332 3322 2222 2233
        SSSS SSSS SSSS SSSS | 3332 3322 2222 2233
        SSSS SSSS SSSS SSSS | 2222 2222 1111 2222''')
    return {'outer': outer, 'inner': [(16, 20, waist), (0, 20, leg)]}

# ------------------------------------------------------------------ rarities: copper -> storm
def _icon(plate, trim, out):
    return dict(P=plate, Q=plate, S='darkcloth', T=trim, C=trim, leather=('leather', -1), buckle=trim, mail='darkcloth', o=out)
RARITIES = {
    'common': dict(layout=lambda: harness(barbute()),               # leather + copper edges
        mat=dict(P='leather', S='darkcloth', T=('copper', -1), R='copper', leather=('leather', -2), buckle='copper'),
        icon=_icon('leather', 'copper', 'leather')),
    'uncommon': dict(layout=lambda: harness(barbute()),             # copper, iron edges
        mat=dict(P='copper', S='darkcloth', T=('iron', -1), R='iron', leather=('leather', -1), buckle='iron'),
        icon=_icon('copper', ('iron', -1), 'copper')),
    'rare': dict(layout=lambda: harness(barbute(horns=True)), horns=1,   # weathered copper, copper edges, horns
        mat=dict(P='oxidized', S='darkcloth', T='copper', R='copper', leather=('leather', -1), buckle='copper'),
        icon=_icon('oxidized', 'copper', 'oxidized')),
    'epic': dict(layout=lambda: harness(barbute(horns=True)), horns=1,   # dark steel, lightning edges
        mat=dict(P='darksteel', S='darkcloth', T=('bolt', -1), R='bolt', leather=('leather', -2), buckle='bolt'),
        icon=_icon('darksteel', ('bolt', -1), 'darksteel')),
    'legendary': dict(layout=lambda: harness(barbute(horns=True)), horns=1,  # black steel, white-hot lightning, gold studs
        mat=dict(P=('darksteel', -1), S=('darkcloth', -1), T='bolt', R=('gold', -1), leather=('leather', -2), buckle=('gold', -1)),
        icon=_icon(('darksteel', -1), 'bolt', 'darksteel')),
}

def build(rarity):
    spec = RARITIES[rarity]; lay = spec['layout'](); out = {}
    for layer in ('outer', 'inner'):
        img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
        for x, y, face in lay[layer]:
            paint(img, x, y, face, spec['mat'])
        out[layer] = img
    return out

ICON_BARBUTE = Face('''
    ................ | ................
    .......oo....... | .......11.......
    ......oTTo...... | ......1651......
    .....ooTToo..... | .....116411.....
    ....oPPPPPPo.... | ....13444420....
    ...oPPPPPPPPo... | ...1356544320...
    ...oTTTTTTTTo... | ...1665554430...
    ...oPkkkkkkPo... | ...14......30...
    ...oPPTkkTPPo... | ...1445..4330...
    ...oPPTkkTPPo... | ...1434..3220...
    ...oPPTkkTPPo... | ...1333..3220...
    ....ooo..ooo.... | ....110..000....
    ................ | ................
    ................ | ................
    ................ | ................
    ................ | ................''')

def icon(rarity, piece):
    """Chestplate, leggings and boots reuse the Bulwark icon shapes for now (same vanilla silhouettes)."""
    spec = RARITIES[rarity]; mat = spec['icon']
    src = {'helmet': ICON_BARBUTE, 'chestplate': bulwark.ICON_CHESTPLATE, 'leggings': bulwark.ICON_LEGGINGS, 'boots': bulwark.ICON_BOOTS}[piece]
    face = Face(mat=[''.join(r) for r in src.mat], shade=[''.join(r) for r in src.shade])
    if piece == 'chestplate':           # the lightning bolt replaces the straight ridge
        for y in (6, 7, 8, 9): face.put(7, y, 'P', '5')
        face.put(9, 6, 'T', '6'); face.put(8, 7, 'T', '6'); face.put(6, 8, 'TTT', '665'); face.put(7, 9, 'T', '6')
    if piece == 'helmet' and spec.get('horns'):
        face.put(10, 4, 'T', '6'); face.put(4, 4, 'T', '6')
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = img.load()
    for y in range(16):
        for x in range(16):
            m, s = face.mat[y][x], face.shade[y][x]
            if m == '.': continue
            r = mat['o'] if m == 'k' else mat[SLOT_OF.get(m, m)]
            rname, shift = r if isinstance(r, tuple) else (r, 0)
            if m == 'k': idx = 0
            elif s == '.': idx = 1 + ((x + y) & 1)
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
        L['outer'].save(f'{dest}/entity/equipment/humanoid/storm_{r}.png')
        L['inner'].save(f'{dest}/entity/equipment/humanoid_leggings/storm_{r}.png')
        for p in PIECES:
            icon(r, p).save(f'{dest}/item/storm_{r}_{p}.png')
        print('wrote', r)

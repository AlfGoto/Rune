"""Gale armor line (Rune 1.1, design ticket #620): worn layers + item icons.
The movement line: the opposite of Bulwark. Cloth and leather, bare arms, open face,
a wind-torn hem, wrapped legs, and (from Rare) wings on the hood and the boots.
Same engine and map format as bulwark.py (MATERIAL | SHADE).
  P cloth, Q leather, T trim, R stud, F feather, l strap, b buckle, k black, . transparent

    python3 gale.py <out dir>
"""
from PIL import Image
from bulwark import Face, fill, paint, ramp, RAMPS, ICON_RAMPS, SLOT_OF, RARITY_ORDER, PIECES

RAMPS.update({
    'linen':   ramp('4a4034', '6b5d4a', '8c7a61', 'ab987b', 'c9b89a', 'e3d6bd'),
    'green':   ramp('14301c', '1f4a2a', '2d6638', '3f8348', '58a05c', '7cbc78'),
    'sky':     ramp('17354f', '22507a', '2f6da0', '4a8cc0', '72acd8', 'a5cdea'),
    'phantom': ramp('1e2438', '2c3552', '3e4a70', '556390', '7482ad', '9aa7c9'),
    'white':   ramp('6f7684', '949aa6', 'b6bbc4', 'd3d7dd', 'eaecef', 'ffffff'),
    'breeze':  ramp('2a2a5c', '40428a', '5b60b5', '7f86d6', 'a8aeea', 'd2d6f8'),
})
def _icon_ramp(name):       # [outline, outline, 5 shades] from a worn ramp
    r = RAMPS[name]; dark = tuple(int(c * 0.6) for c in r[0][:3]) + (255,)
    return [dark, r[0], r[1], r[2], r[3], r[4], r[5]]
for _n in ('linen', 'green', 'sky', 'phantom', 'white', 'breeze'):
    ICON_RAMPS[_n] = _icon_ramp(_n)

def hood(feather=False, wings=False):
    hR = Face('''
        PPPPPPPP | 34444433
        PPPPPPPP | 33444333
        PPPPPPPT | 23333334
        PPPPPPT. | 2333334.
        PPPPPPT. | 2233334.
        PPPPPT.. | 122334..
        PPPPPT.. | 122234..
        PPPPT... | 11223...''')
    hF = Face('''
        PPPPPPPP | 34444443
        TTTTTTTT | 44555444
        T......T | 4......3
        ........ | ........
        ........ | ........
        ........ | ........
        ........ | ........
        ........ | ........''')
    hB = Face('''
        PPPPPPPP | 34444443
        PPPPPPPP | 33443433
        PPPPPPPP | 23342332
        PPPPPPPP | 23342332
        PPPPPPPP | 22332322
        PPPPPPPP | 12332321
        PPPPPPPP | 12232221
        .PPPPPP. | .122221.''')
    top = Face('''
        PPPPPPPP | 23444432
        PPPPPPPP | 34444443
        PPPPPPPP | 34454443
        PPPPPPPP | 34454443
        PPPPPPPP | 34454443
        PPPPPPPP | 34444443
        PPPPPPPP | 34444443
        PPPPPPPP | 33444433''')
    # hat layer: a thicker rim around the face, then the feather / wings
    def rim():
        return Face('''
            ........ | ........
            .......T | .......4
            .......T | .......5
            ......T. | ......5.
            ......T. | ......4.
            .....T.. | .....4..
            .....T.. | .....4..
            ....T... | ....3...''')
    tR, tL = rim(), rim()
    tF = Face('''
        ........ | ........
        TTTTTTTT | 45555544
        T......T | 5......4
        ........ | ........
        ........ | ........
        ........ | ........
        ........ | ........
        ........ | ........''')
    tB = Face(mat=['........'] * 8, shade=['........'] * 8)
    if wings:
        for f in (tR, tL):
            f.put(0, 1, 'FFF', '544'); f.put(0, 2, 'FFFFF', '45544')
            f.put(1, 3, 'FFFFR', '34555'); f.put(3, 4, 'FF', '33')
    elif feather:               # one feather, on the right side only
        tR.put(1, 1, 'FF', '54'); tR.put(2, 2, 'FF', '54'); tR.put(4, 3, 'F', '4'); tR.put(5, 4, 'R', '5')
    return [(0, 8, hR + hF + hR.mirror() + hB), (8, 0, top), (32, 8, tR + tF + tL.mirror() + tB)]

def outfit(helm, wings=False):
    # tunic: leather jerkin, baldric across the chest, cloth cowl on the back, torn cloth hem
    bR = Face('''
        .... | ....
        .... | ....
        .... | ....
        QQQQ | 3333
        QQQQ | 3333
        QQQQ | 2332
        QQQQ | 2222
        llll | 3333
        PPPP | 3443
        PPPP | 3333
        .PP. | .33.
        .... | ....''')
    bF = Face('''
        QlQ..QQQ | 434..443
        QQlQQQQQ | 44433332
        QQQlQQQQ | 34443332
        QQQQbQQQ | 33445332
        QQQQQlQQ | 33344432
        QQQQQQlQ | 23334442
        QQQQQQQl | 23333344
        lllbblll | 33354333
        PPPPPPPP | 34444443
        PPPPPPPP | 33443332
        .PPPPPP. | .334332.
        .P.PP.P. | .3.33.2.''')
    bB = Face('''
        PPPPPPlP | 34444443
        PPPPPlPP | 33444433
        PPPPlPPP | 23344332
        QPPlPPPQ | 32343323
        QQlPPPQQ | 33432233
        QlQQPQQQ | 34332333
        lQQQQQQQ | 43333332
        llllllll | 33333333
        PPPPPPPP | 34444443
        PPPPPPPP | 33443332
        .PPPPPP. | .334332.
        .P.PP.P. | .3.33.2.''')
    b_top = Face(mat=['PPP..PPP'] * 4, shade=['444..444'] * 4)
    # arm: outer | front | inner | back. Cloth cap sleeve, bare arm, leather bracer, bare hand
    arm = Face('''
        PPPP PPPP PPPP PPPP | 4444 4443 3333 3444
        PPPP PPPP .... PPPP | 4443 4433 .... 3344
        PPPP PPP. .... .PPP | 3333 333. .... .333
        TTTT TT.. .... ..TT | 4443 44.. .... ..44
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        TTTT TTTT QQQQ TTTT | 4443 4443 2222 3444
        QQQQ QQQQ QQQQ QQQQ | 3332 3322 2222 2233
        QRQQ QQQQ QQQQ QQQQ | 3532 3322 2222 2233
        .... .... .... .... | .... .... .... ....''')
    a_top = fill(4, 4, 'P', 4)
    # boots: short, folded cuff, laces; wings on the outer ankle from Rare
    boot = Face('''
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        TTTT TTTT TTTT TTTT | 4443 4443 3333 3444
        QQQQ QllQ QQQQ QQQQ | 3443 4443 2222 3344
        QQQQ QQQQ QQQQ QQQQ | 3332 3332 2222 2332
        QQQQ QQQQ QQQQ QQQQ | 2221 2332 1111 1222''')
    if wings:
        boot.put(0, 5, 'FF', '54'); boot.put(0, 6, 'FFF', '455'); boot.put(1, 7, 'FFR', '345')
    sole = fill(4, 4, 'k', 0)
    outer = helm + [(16, 20, bR + bF + bR.mirror() + bB), (20, 16, b_top),
                    (40, 20, arm), (44, 16, a_top), (0, 20, boot), (8, 16, sole)]
    # leggings layer: belt + pouch, loose trousers, knee band, spiral leg wraps
    waist = Face(mat=['.' * 24] * 7 + ['llll' + 'lllbblll' + 'llll' + 'llllllll', 'PPPP' + 'PPPPPPQQ' + 'PPPP' + 'PPPPPPPP',
                                       'PPPP' + 'PPPPPPQQ' + 'PPPP' + 'PPPPPPPP'] + ['P' * 24] * 2,
                 shade=['.' * 24] * 7 + ['3333' + '33354333' + '3333' + '33333333', '3333' + '34444443' + '3333' + '33333333',
                                         '3333' + '33443332' + '3333' + '33333333', '2' * 24, '2' * 24])
    leg = Face('''
        PPPP PPPP PPPP PPPP | 4443 4433 2222 3344
        PPPP PPPP PPPP PPPP | 4433 4433 2222 3344
        PPPP PPPP PPPP PPPP | 3433 3432 2222 2343
        PPPP PPPP PPPP PPPP | 3332 3332 2222 2333
        PPPP PPPP PPPP PPPP | 3332 3322 2222 2233
        QQQQ QQQQ PPPP QQQQ | 4443 4443 2222 3444
        PPPP PPPP PPPP PPPP | 2332 2322 1111 2232
        PPPP PPPP PPPP PPPP | 3333 3333 2222 3333
        PPPP PPPP PPPP PPPP | 3333 3333 2222 3333
        PPPP PPPP PPPP PPPP | 3333 3333 2222 3333
        PPPP PPPP PPPP PPPP | 3333 3333 2222 3333
        PPPP PPPP PPPP PPPP | 2222 2222 1111 2222''')
    for y in range(7, 12):                      # one strap spiralling down the shin
        for x in range(16):
            if (x + y) % 4 == 0: leg.put(x, y, 'l', '4')
    return {'outer': outer, 'inner': [(16, 20, waist), (0, 20, leg)]}

# ------------------------------------------------------------------ rarities: earth -> wind
RARITIES = {
    'common': dict(                                   # undyed linen + leather
        layout=lambda: outfit(hood()),
        mat=dict(P='linen', Q='leather', T=('linen', 1), R='iron', F='white', leather=('leather', -1), buckle='iron'),
        icon=dict(P='linen', Q='leather', T='linen', F='white', leather=('leather', -1), buckle='iron', o='leather')),
    'uncommon': dict(                                 # ranger green + leather, one feather
        layout=lambda: outfit(hood(feather=True)), feather=1,
        mat=dict(P='green', Q='leather', T=('leather', 1), R='iron', F='white', leather=('leather', -1), buckle='iron'),
        icon=dict(P='green', Q='leather', T='leather', F='white', leather=('leather', -1), buckle='iron', o='leather')),
    'rare': dict(                                     # sky blue + gold, white wings
        layout=lambda: outfit(hood(wings=True), wings=True), wings=1,
        mat=dict(P='sky', Q=('leather', 1), T=('gold', -1), R=('gold', -1), F='white', leather='leather', buckle=('gold', -1)),
        icon=dict(P='sky', Q='leather', T=('gold', -1), F='white', leather='leather', buckle=('gold', -1), o='leather')),
    'epic': dict(                                     # phantom membrane + breeze
        layout=lambda: outfit(hood(wings=True), wings=True), wings=1,
        mat=dict(P='phantom', Q=('leather', -1), T='breeze', R='breeze', F=('breeze', 1), leather=('leather', -2), buckle='breeze'),
        icon=dict(P='phantom', Q=('leather', -1), T='breeze', F='breeze', leather=('leather', -1), buckle='breeze', o='phantom')),
    'legendary': dict(                                # white cloth, breeze-forged leather, gold wings
        layout=lambda: outfit(hood(wings=True), wings=True), wings=1,
        mat=dict(P='white', Q='breeze', T=('gold', -1), R=('gold', -1), F='gold', leather=('breeze', -2), buckle=('gold', -1)),
        icon=dict(P='white', Q='breeze', T=('gold', -1), F=('gold', -1), leather=('breeze', -1), buckle=('gold', -1), o='breeze')),
}

def build(rarity):
    spec = RARITIES[rarity]; lay = spec['layout'](); out = {}
    for layer in ('outer', 'inner'):
        img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
        for x, y, face in lay[layer]:
            paint(img, x, y, face, spec['mat'])
        out[layer] = img
    return out

# ------------------------------------------------------------------ icons (vanilla armour silhouettes)
ICON_HOOD = Face('''
    ................ | ................
    ................ | ................
    ................ | ................
    .....oooooo..... | .....111111.....
    ....oPPPPPPo.... | ....13444420....
    ...oPPPPPPPPo... | ...1356544320...
    ...oPPPPPPPPo... | ...1455443330...
    ...oPTkkkkTPo... | ...145....430...
    ...oPTkkkkTPo... | ...145....430...
    ...oPTkkkkTPo... | ...144....320...
    ...oPPkkkkPPo... | ...133....220...
    ....oo....oo.... | ....10....00....
    ................ | ................
    ................ | ................
    ................ | ................
    ................ | ................''')
ICON_TUNIC = Face('''
    ................ | ................
    ................ | ................
    .ooooo....ooooo. | .11111....11111.
    .oPPPo....oPPPo. | .16541....16541.
    .oPPPPo..oPPPPo. | .154431..135441.
    .oPPPTQooQTPPPo. | .14445311344441.
    .oTTQlQQQQQQTTo. | .12346555444321.
    .ooQQQlQQQQQQoo. | .00255544444200.
    ...oQQQQlQQQo... | ...0554454440...
    ...oQQQQQlQQo... | ...0454445430...
    ...olllbblllo... | ...0344654330...
    ...oPPPPPPPPo... | ...0344444330...
    ...oPPPPPPPPo... | ...0233333320...
    ....oPPPPPPo.... | ....02333320....
    .....oooooo..... | .....000000.....
    ................ | ................''')
ICON_TROUSERS = Face('''
    ................ | ................
    ................ | ................
    ....oooooooo.... | ....11111110....
    ...olllbblllo... | ...1565654430...
    ...oPPPPPPPPo... | ...1554444430...
    ...oPPPPPPPPo... | ...1543334430...
    ...oPPPooPPPo... | ...1543002430...
    ...oPPo..oPPo... | ...1440..0430...
    ...oPPo..oPPo... | ...1430..1430...
    ...oQQo..oQQo... | ...1540..1540...
    ...oPlo..olPo... | ...1350..0530...
    ...olPo..oPlo... | ...1520..0250...
    ...oPlo..olPo... | ...0240..0420...
    ...oooo..oooo... | ...0000..0000...
    ................ | ................
    ................ | ................''')
ICON_SHOES = Face('''
    ................ | ................
    ................ | ................
    ................ | ................
    ....ooo..ooo.... | ....111..111....
    ...oTTo..oTTo... | ...1650..1650...
    ...oQQo..oQQo... | ...1550..1540...
    ...oQQo..oQQo... | ...1540..1440...
    ...oQQo..oQQo... | ...1440..1440...
    ...oQQo..oQQo... | ...1430..1440...
    ..oQQQo..oQQQo.. | ..14430..13430..
    .oQQQQo..oQQQQo. | .144320..123430.
    .oQQQoo..ooQQQo. | .133200..003320.
    .oooo......oooo. | .1000......0000.
    ................ | ................
    ................ | ................
    ................ | ................''')

def icon(rarity, piece):
    spec = RARITIES[rarity]; mat = spec['icon']
    src = {'helmet': ICON_HOOD, 'chestplate': ICON_TUNIC, 'leggings': ICON_TROUSERS, 'boots': ICON_SHOES}[piece]
    face = Face(mat=[''.join(r) for r in src.mat], shade=[''.join(r) for r in src.shade])
    if piece == 'helmet' and spec.get('wings'):
        face.put(9, 5, 'FFF', '654'); face.put(10, 6, 'FF', '54')
    elif piece == 'helmet' and spec.get('feather'):
        face.put(10, 5, 'FF', '65')
    if piece == 'boots' and spec.get('wings'):
        face.put(4, 5, 'F', '6'); face.put(4, 6, 'F', '5'); face.put(11, 5, 'F', '6'); face.put(11, 6, 'F', '5')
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
        L['outer'].save(f'{dest}/entity/equipment/humanoid/gale_{r}.png')
        L['inner'].save(f'{dest}/entity/equipment/humanoid_leggings/gale_{r}.png')
        for p in PIECES:
            icon(r, p).save(f'{dest}/item/gale_{r}_{p}.png')
        print('wrote', r)

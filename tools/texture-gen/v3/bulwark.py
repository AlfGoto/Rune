"""Bulwark armor line (Rune 1.1, design ticket #616): worn layers + item icons.

Nothing is painted by hand. Every UV island of the vanilla armour model is written as two
ASCII maps side by side:  MATERIAL | SHADE.
  material: P main plate, Q accent plate, S secondary plate, T trim / rolled edge, R rivet,
            C comb, N helmet metal, m mail, l leather strap, b buckle, k black, . transparent
  shade:    0 (darkest) .. 5 (highlight) on that material's 6-colour ramp ('.' on mail = dither)
A Rarity is a table "material -> ramp" (the material ladder) plus a few options of the layout.

    python3 bulwark.py <out dir>          (Pillow only, no vanilla assets needed)
writes  entity/equipment/humanoid/bulwark_<rarity>.png            (helmet, chestplate, arms, boots)
        entity/equipment/humanoid_leggings/bulwark_<rarity>.png   (waist + legs)
        item/bulwark_<rarity>_<piece>.png                         (20 icons)
export_all.py calls build() and icon() of the four armor lines (bulwark, gale, storm, verdant).
"""
from PIL import Image

RARITY_ORDER = ['common', 'uncommon', 'rare', 'epic', 'legendary']
PIECES = ['helmet', 'chestplate', 'leggings', 'boots']

# ------------------------------------------------------------------ ramps (dark -> highlight)
def ramp(*hexes): return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for h in hexes]
RAMPS = {
    'iron':      ramp('22242c', '484b56', '747882', 'a2a5ad', 'cdcfd3', 'f5f5f6'),
    'gold':      ramp('4a340f', '825d16', 'b8811a', 'e2ab1c', 'f6d83c', 'fdf79a'),
    'diamond':   ramp('0b3a36', '11695f', '1aa59f', '2fd0c0', '74f0e2', 'd4fef6'),
    'netherite': ramp('120e0f', '211b1d', '31292c', '443a3f', '5d565d', '837886'),
    'leather':   ramp('2a190e', '452a18', '643d23', '835433', 'a26f47', 'bf8c5f'),
    'mail':      ramp('15171f', '242732', '363a48', '4b505f', '666b7a', '868b98'),
    'quilt':     ramp('17120f', '271f1a', '382d26', '4b3d33', '5f4e42', '766354'),
}

# ------------------------------------------------------------------ islands
class Face:
    """material/shade maps of one box face (or a whole wrap strip)."""
    def __init__(self, text=None, mat=None, shade=None):
        if text is not None:
            mat, shade = [], []
            for line in text.strip().splitlines():
                a, b = line.split('|')
                mat.append(a.replace(' ', '')); shade.append(b.replace(' ', ''))
        self.mat, self.shade = [list(r) for r in mat], [list(r) for r in shade]
        w = len(self.mat[0])
        assert all(len(r) == w for r in self.mat) and all(len(r) == w for r in self.shade) \
            and len(self.mat) == len(self.shade), text
    def mirror(self): return Face(mat=[r[::-1] for r in self.mat], shade=[r[::-1] for r in self.shade])
    def __add__(self, o):
        return Face(mat=[a + b for a, b in zip(self.mat, o.mat)], shade=[a + b for a, b in zip(self.shade, o.shade)])
    def put(self, x, y, mats, shades):
        """overwrite a horizontal run starting at (x, y)"""
        for i, (m, s) in enumerate(zip(mats, shades)):
            self.mat[y][x + i], self.shade[y][x + i] = m, s
        return self

def fill(w, h, m, s): return Face(mat=[m * w] * h, shade=[str(s) * w] * h)

SLOT_OF = {'m': 'mail', 'l': 'leather', 'b': 'buckle'}

def paint(img, x0, y0, face, mat):
    px = img.load()
    for y, (mrow, srow) in enumerate(zip(face.mat, face.shade)):
        for x, (m, s) in enumerate(zip(mrow, srow)):
            if m == '.': continue
            if m == 'k':
                col = RAMPS['mail'][0]
            else:
                r = mat[SLOT_OF.get(m, m)]
                rname, shift = r if isinstance(r, tuple) else (r, 0)
                idx = 1 + ((x + y) & 1) if s == '.' else int(s)      # '.' = dither
                col = RAMPS[rname][max(0, min(5, idx + shift))]
            px[x0 + x, y0 + y] = col

# ------------------------------------------------------------------ helmets
def closed_helm(cross=False, crown=False):
    """Great helm: brow band + nose ridge, open eye slits, visor plate and comb on the hat layer."""
    # R = player's right side (col 7 = front edge); the left side is its mirror
    hR = Face('''
        PPPPPPPP | 34444433
        PPPPPPPP | 33444333
        PPPPPPTT | 23333255
        PPPPRQQQ | 23325443
        PPPPPQQQ | 22332330
        PPPPPPQQ | 12233233
        SSSSSSSQ | 33333322
        SSSSSSSS | 12222211''')
    hF = Face('''
        PPPPPPPP | 34453332
        PPPPPPPP | 33453332
        TTTTTTTT | 55554443
        QQQQQQQQ | 34443332
        Q..QQ..Q | 0..11..0
        QQQQQQQQ | 34243232
        SQQQQQQS | 13343321
        SSSQQSSS | 11232110''')
    hB = Face('''
        PPPPPPPP | 34453443
        PPPPPPPP | 33453332
        PPPPPPPP | 23343332
        PPPPPPPP | 23342322
        PPPPPPPP | 22242221
        SSSSSSSS | 44444443
        SSSSSSSS | 11111111
        SSSSSSSS | 33333332''')
    top = Face('''
        PPPPPPPP | 23353332
        PPPPPPPP | 34453433
        PPPPPPPP | 34453443
        PPPPPPPP | 34453443
        PPPPPPPP | 34453443
        PPPPPPPP | 34453443
        PPPPPPPP | 34453433
        PPPPPPPP | 33453332''')
    bot = Face('''
        SSSSSSSS | 11111111
        S......S | 1......1
        S......S | 1......1
        S......S | 1......1
        S......S | 1......1
        S......S | 1......1
        S......S | 1......1
        SSSSSSSS | 11111111''')
    # hat layer (0.5 px outside the helmet): visor plate, comb, flared tail
    tR = Face('''
        ........ | ........
        ........ | ........
        ......TT | ......55
        ....RQQQ | ....5443
        .....QQQ | .....330
        ......QQ | ......33
        SSSSS... | 44444...
        SSSSS... | 22222...''')
    tF = Face('''
        ...CC... | ...53...
        ...CC... | ...53...
        TTTTTTTT | 55554443
        QQQQQQQQ | 34443332
        Q..QQ..Q | 0..11..0
        .QQQQQQ. | .424323.
        ..QQQQ.. | ..3432..
        ........ | ........''')
    tB = Face('''
        ...CC... | ...53...
        ...CC... | ...53...
        ...CC... | ...53...
        ...CC... | ...53...
        ...CC... | ...53...
        ........ | ........
        SSSSSSSS | 44444443
        SSSSSSSS | 22222221''')
    t_top = Face(mat=['...CC...'] * 8, shade=['...53...'] * 8)
    if cross:       # the nose ridge becomes a trim bar: brow band + bar = a cross on the face
        for f in (hF, tF):
            f.put(3, 3, 'T', '5'); f.put(3, 5, 'T', '5'); f.put(3, 6, 'T', '4')
        hF.put(3, 7, 'T', '4')
    if crown:       # a coronet of points around the skull (hat layer)
        tR.put(0, 0, 'T.T.T.T.', '4.4.4.5.'); tR.put(0, 1, 'TTTTTTTT', '33333344')
        tF.put(0, 0, 'T.TCCT.T', '5.5535.4'); tF.put(0, 1, 'TTTCCTTT', '44453433')
        tB.put(0, 0, 'T.TCCT.T', '4.4535.4'); tB.put(0, 1, 'TTTCCTTT', '33353333')
    return [(0, 8, hR + hF + hR.mirror() + hB), (8, 0, top), (16, 0, bot),
            (32, 8, tR + tF + tR.mirror() + tB), (40, 0, t_top)]

def kettle_helm():
    """Common: an iron kettle hat with a nose bar over a leather coif, face open."""
    hR = Face('''
        NNNNNNNN | 34444433
        NNRNNRNN | 22523522
        TTTTTTTT | 44444455
        PPPPPPPP | 22222222
        PPPPPPPP | 33333343
        PPPPPPP. | 2333334.
        PRPPPP.. | 254433..
        PPPPPl.. | 122223..''')
    hF = Face('''
        NNNNNNNN | 34453332
        NRNNNNRN | 25353252
        TTTTTTTT | 55554443
        P..TT..P | 2..53..2
        P..TT..P | 4..42..3
        P......P | 4......3
        PP....PP | 33....22
        PllllllP | 23333322''')
    hB = Face('''
        NNNNNNNN | 34453443
        NRNNNNRN | 25353252
        TTTTTTTT | 44444443
        PPPPPPPP | 22222222
        PPPPPPPP | 33433332
        PPPPPPPP | 33333332
        PRPPPPRP | 25433352
        PPPPPPPP | 12222221''')
    top = Face('''
        NNNNNNNN | 23353332
        NNNNNNNN | 34453433
        NNNNNNNN | 34453443
        NNNNNNNN | 34453443
        NNNNNNNN | 34453443
        NNNNNNNN | 34453443
        NNNNNNNN | 34453433
        NNNNNNNN | 33453332''')
    bot = Face('''
        PPPPPPPP | 11111111
        P......P | 1......1
        P......P | 1......1
        P......P | 1......1
        P......P | 1......1
        P......P | 1......1
        P......P | 1......1
        PPPPPPPP | 11111111''')
    # hat layer: the brim stands out all around
    brim = Face(mat=['.' * 32] * 2 + ['T' * 32] + ['.' * 32] * 5,
                shade=['.' * 32] * 2 + ['44444455' + '55554443' + '54444444' + '44444443'] + ['.' * 32] * 5)
    return [(0, 8, hR + hF + hR.mirror() + hB), (8, 0, top), (16, 0, bot), (32, 8, brim)]

# ------------------------------------------------------------------ the harness (all rarities)
def harness(helm, ridge=False):
    """Cuirass, arms, boots (outer layer) and waist + legs (leggings layer).
    The pauldron rim is ONE diagonal that starts on the torso and runs down to the outer arm;
    tassets and gauntlet cuffs repeat that diagonal. Dark mail shows in the triangles between."""
    bR = Face('''
        .... | ....
        .... | ....
        .... | ....
        mmmm | ....
        mmmm | ....
        mmmm | ....
        mmmm | ....
        mmmm | ....
        llll | 3333
        SSSS | 3333
        SSSS | 3333
        TTTT | 4444''')
    bF = Face('''
        QQSSSSQQ | 44233243
        QTSSSSTQ | 45122153
        TmPPPPmT | 5.4543.5
        mRPPPPRm | .545435.
        mPPPPPPm | .445433.
        mPPPPPPm | .444433.
        mPPPPPPm | .344332.
        mTTTTTTm | .455443.
        lllbblll | 33354332
        SSSSSSSS | 34444443
        SRSSSSRS | 35433353
        TTT..TTT | 454..443''')
    bB = Face('''
        QQSSSSQQ | 44233243
        QTSSSSTQ | 45122153
        TmPPPPmT | 5.4334.5
        mPPPPPPm | .443343.
        mPPPPPPm | .443343.
        mPPPPPPm | .443333.
        mPPPPPPm | .343332.
        mTTTTTTm | .454443.
        llllllll | 33333332
        SSSSSSSS | 34444443
        SRSSSSRS | 35433353
        TTTTTTTT | 45444443''')
    if ridge:       # the breastplate's centre ridge becomes a trim line
        for y, s in zip(range(2, 7), '55444'):
            bF.put(3, y, 'T', s)
    b_top = Face('''
        QQSSSSQQ | 44222244
        QQS..SQQ | 442..244
        QQS..SQQ | 442..244
        QQSSSSQQ | 44222244''')
    # arm: outer | front | inner | back (right arm; the game mirrors it for the left)
    arm = Face('''
        QQQQ QQQQ QQQQ QQQQ | 4444 4444 3333 4444
        QQQQ QQQQ mmmm QQQQ | 4554 4543 .... 3444
        QQQQ QQQQ mmmm QQQQ | 4444 4434 .... 4344
        QQQQ QQQT mmmm TQQQ | 4444 4345 .... 5434
        QQQQ QQTm mmmm mTQQ | 3333 345. .... .543
        QQQQ QTmP .... PmTQ | 4443 45.3 .... 3.54
        TTTT TmPP .... PPmT | 5554 5.32 .... 23.5
        mmmm mPPP .... PPPm | .... .322 .... 223.
        PQQP PPPP mmmm PPPP | 2552 2322 .... 2232
        PPPP PPPP PPPP PPPP | 2332 2322 2222 2232
        TTTT TTTT TTTT TTTT | 5554 5544 3333 4455
        PPPP PPPP llll PPPP | 3433 3332 2222 2333''')
    a_top = Face('''
        QQQQ | 3443
        QQQQ | 4543
        QQQQ | 4443
        QQQQ | 3433''')
    a_bot = fill(4, 4, 'l', 1)
    # boots (outer layer legs): pointed greave, ankle, sabaton with a toe cap
    boot = Face('''
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        .TT. .TT. .... .... | .55. .55. .... ....
        TPPT TPPT TTTT TTTT | 5445 5445 4444 4444
        PPPP PPPP PPPP lbll | 4443 4543 3333 3533
        PPPP PPPP PPPP PPPP | 3433 4433 3333 2332
        SSSS SSSS SSSS SSSS | 2222 2222 1111 2222
        SSSS SSSS SSSS SSSS | 3332 3332 2222 3332
        PPPP QQQQ PPPP PPPP | 2322 4543 2222 2221''')
    sole = fill(4, 4, 'k', 0)
    outer = helm + [(16, 20, bR + bF + bR.mirror() + bB), (20, 16, b_top),
                    (40, 20, arm), (44, 16, a_top), (48, 16, a_bot), (0, 20, boot), (8, 16, sole)]
    # leggings layer: war belt + mail skirt on the waist; tassets, knee cops, shin plates on the legs
    waist = Face(mat=['.' * 24] * 7 + ['llll' + 'lllbblll' + 'llll' + 'llllllll', 'l' * 24] + ['m' * 24] * 3,
                 shade=['.' * 24] * 7 + ['3333' + '33354333' + '3333' + '33333333', '2' * 24] + ['.' * 24] * 3)
    leg = Face('''
        PPPP PPPP mmmm PPPP | 4443 4433 .... 3344
        PPPP PPPT mmmm TPPP | 4443 4435 .... 5344
        PPPP PPTm mmmm mTPP | 4433 445. .... .544
        PPPP PTmS mmmm SmTP | 3333 45.2 .... 2.54
        TTTT TmSS mmmm SSmT | 5554 5.32 .... 23.5
        mmmm mSSS mmmm SSSm | .... .322 .... 223.
        QQQQ QQQQ mmmm ..QQ | 4543 4543 .... ..34
        QQQQ QQQQ mmmm ..QQ | 3432 3432 .... ..23
        mQQm mQQm mmmm mmmm | .32. .32. .... ....
        SSSS SSSS mmmm SSSS | 2322 2322 .... 2222
        SSSS SSSS mmmm SSSS | 2322 2322 .... 2222
        SSSS SSSS mmmm SSSS | 1211 1211 .... 1111''')
    inner = [(16, 20, waist), (0, 20, leg)]
    return {'outer': outer, 'inner': inner}

# ------------------------------------------------------------------ rarities = the material ladder
#   mat  = ramps of the worn layers,  icon = ramps of the 16x16 icons (vanilla item colours)
RARITIES = {
    'common': dict(                                   # leather + a little iron
        layout=lambda: harness(kettle_helm()), helm='kettle',
        mat=dict(P='leather', Q='leather', S=('leather', -1), N='iron', T=('iron', -2), R=('iron', -1), C='iron',
                 mail='quilt', leather=('leather', -2), buckle='iron'),
        icon=dict(P='leather', Q='leather', S=('leather', -1), N='iron', T=('iron', -1), C='iron',
                  mail='quilt', leather=('leather', -2), buckle='iron', o='leather')),
    'uncommon': dict(                                 # iron
        layout=lambda: harness(closed_helm()),
        mat=dict(P='iron', Q='iron', S='iron', T='iron', R='iron', C='iron',
                 mail='mail', leather='leather', buckle='iron'),
        icon=dict(P='iron', Q='iron', S=('iron', -1), T='iron', C='iron',
                  mail='mail', leather='leather', buckle='iron', o='iron')),
    'rare': dict(                                     # iron / gold
        layout=lambda: harness(closed_helm(cross=True), ridge=True),
        mat=dict(P='iron', Q='iron', S='iron', T=('gold', -1), R=('gold', -1), C=('gold', -1),
                 mail='mail', leather='leather', buckle=('gold', -1)),
        icon=dict(P='iron', Q='iron', S=('iron', -1), T=('gold', -1), C=('gold', -1),
                  mail='mail', leather='leather', buckle=('gold', -1), o='iron')),
    'epic': dict(                                     # iron / diamond
        layout=lambda: harness(closed_helm(cross=True), ridge=True),
        mat=dict(P='iron', Q=('diamond', -1), S='iron', T='diamond', R='diamond', C=('diamond', -1),
                 mail='mail', leather='leather', buckle='diamond'),
        icon=dict(P='iron', Q=('diamond', -1), S=('iron', -1), T=('diamond', -1), C=('diamond', -1),
                  mail='mail', leather='leather', buckle=('diamond', -1), o='iron')),
    'legendary': dict(                                # iron / netherite
        layout=lambda: harness(closed_helm(cross=True, crown=True), ridge=True), helm='crown',
        mat=dict(P='netherite', Q='netherite', S='netherite', T=('iron', -2), R=('iron', -1), C=('iron', -1),
                 mail='mail', leather=('leather', -1), buckle='iron'),
        icon=dict(P='netherite', Q='netherite', S=('netherite', -1), T=('iron', -1), C=('iron', -1),
                  mail='mail', leather=('leather', -1), buckle='iron', o='netherite')),
}

# ------------------------------------------------------------------ item icons (strict 16x16)
# Vanilla 26.1 item ramps: [outline, outline, dark, mid, light, lighter, highlight]
# (iron/golden/diamond/netherite_chestplate.png; leather = its grey ramp x the default dye a06540)
ICON_RAMPS = {
    'iron':      ramp('191919', '2d2d2d', '6b6b6b', '969696', 'c6c6c6', 'd8d8d8', 'ffffff'),
    'gold':      ramp('3f2e0e', '825d16', 'dc9613', 'e9b115', 'eaee57', 'fdff76', 'ffffff'),
    'diamond':   ramp('082520', '0e3f36', '1aaaa7', '20c5b5', '4aedd9', 'a1fbe8', 'ffffff'),
    'netherite': ramp('171111', '271c1d', '352d2d', '473e3f', '4d494d', '5d565d', '766a76'),
    'leather':   ramp('21150d', '342115', '482e1d', '5e3b26', '70472d', '825234', '9a6642'),
    'mail':      ramp('15171f', '242732', '363a48', '4b505f', '666b7a', '868b98', 'a4a8b3'),
    'quilt':     ramp('17120f', '271f1a', '382d26', '4b3d33', '5f4e42', '766354', '8a7767'),
}
# The silhouettes are the vanilla iron_<piece>.png shapes (same outline, same light), with the
# Bulwark features on top: comb + brow band + nose bar + eye slit, the diagonal pauldron rims and
# centre ridge, war belt + tasset rims + knee cops, pointed greaves + toe caps.
# 'o' = outline (shade 0/1), 'k' = dark inside. Digits index the 7-colour ramps above.
ICON_HELMET = Face('''
    ................ | ................
    .......oo....... | .......11.......
    ......oCCo...... | ......1641......
    .....ooCCoo..... | .....116411.....
    ....oPPCCPPo.... | ....13464420....
    ...oPPPCCPPPo... | ...1356644320...
    ...oPPPCCPPPo... | ...1455643330...
    ...oTTTTTTTTo... | ...1665554430...
    ...oQkkTTkkQo... | ...14..64..30...
    ...oQQQTTQQQo... | ...1544643330...
    ...oQQQTTQQQo... | ...1433532220...
    ....oooooooo.... | ....11000000....
    ................ | ................
    ................ | ................
    ................ | ................
    ................ | ................''')
def icon_crowned_helmet():
    f = Face(mat=[''.join(r) for r in ICON_HELMET.mat], shade=[''.join(r) for r in ICON_HELMET.shade])
    f.put(0, 1, '.....o.oo.o.....', '.....1.11.1.....')
    f.put(0, 2, '....oToCCoTo....', '....16164161....')
    f.put(0, 3, '....oTTCCTTo....', '....15564551....')
    return f
ICON_KETTLE = Face('''
    ................ | ................
    ................ | ................
    ................ | ................
    .....oooooo..... | .....111111.....
    ....oNNNNNNo.... | ....13444420....
    ..ooNNNNNNNNoo.. | ..113565443200..
    .oTTTTTTTTTTTTo. | .15666555444330.
    ..ooPPkTTkPPoo.. | ..0144.64.3300..
    ...oPPkTTkPPo... | ...143.53.330...
    ...oPPkkkkPPo... | ...143....230...
    ...oPPkkkkPPo... | ...132....220...
    ....oo....oo.... | ....10....00....
    ................ | ................
    ................ | ................
    ................ | ................
    ................ | ................''')
ICON_CHESTPLATE = Face('''
    ................ | ................
    ................ | ................
    .ooooo....ooooo. | .11111....11111.
    .oQQQo....oQQQo. | .16541....16541.
    .oQQQTo..oTQQQo. | .154461..155441.
    .oQQTmPooPmTQQo. | .1446.4113.5441.
    .oQTmPPTPPPmTQo. | .126.656544.521.
    .oomPPPTPPPPmoo. | .00.55564444.00.
    ...oPPPTPPPPo... | ...0554644440...
    ...oPPPTPPPPo... | ...0454544430...
    ...oTTTTTTTTo... | ...0566655540...
    ...olllbblllo... | ...0344654330...
    ...oSSSSSSSSo... | ...0234333320...
    ....oTTTTTTo.... | ....04555430....
    .....oooooo..... | .....000000.....
    ................ | ................''')
ICON_LEGGINGS = Face('''
    ................ | ................
    ................ | ................
    ....oooooooo.... | ....11111110....
    ...olllbblllo... | ...1565654430...
    ...oPPPPPPPPo... | ...1554444430...
    ...oPPPTTPPPo... | ...1544654430...
    ...oPPTooTPPo... | ...1546005430...
    ...oPTo..oTPo... | ...1460..0530...
    ...oTmo..omTo... | ...16.0..1.50...
    ...ommo..ommo... | ...1..0..1..0...
    ...oQQo..oQQo... | ...1540..0540...
    ...oSSo..oSSo... | ...1320..0320...
    ...oSSo..oSSo... | ...0220..0220...
    ...oooo..oooo... | ...0000..0000...
    ................ | ................
    ................ | ................''')
ICON_BOOTS = Face('''
    ................ | ................
    ................ | ................
    .....o....o..... | .....1....1.....
    ....oTo..oTo.... | ....161..161....
    ...oTTo..oTTo... | ...1650..1650...
    ...oPPo..oPPo... | ...1550..1540...
    ...ollo..ollo... | ...1540..1440...
    ...oPPo..oPPo... | ...1440..1440...
    ...oSSo..oSSo... | ...1320..1330...
    ..oPPPo..oPPPo.. | ..14430..13430..
    .oQQPPo..oPPQQo. | .155320..123540.
    .oQQPoo..ooPQQo. | .144200..002430.
    .oooo......oooo. | .1000......0000.
    ................ | ................
    ................ | ................
    ................ | ................''')

def icon(rarity, piece):
    """-> 16x16 item icon bulwark_<rarity>_<piece>"""
    spec = RARITIES[rarity]
    mat = dict(spec['icon'])
    if piece == 'helmet':
        face = {'kettle': ICON_KETTLE, 'crown': icon_crowned_helmet()}.get(spec.get('helm'), ICON_HELMET)
        if spec.get('helm') == 'kettle': mat['o'] = mat['N']        # the iron hat keeps an iron outline
    else:
        face = {'chestplate': ICON_CHESTPLATE, 'leggings': ICON_LEGGINGS, 'boots': ICON_BOOTS}[piece]
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = img.load()
    for y in range(16):
        for x in range(16):
            m, s = face.mat[y][x], face.shade[y][x]
            if m == '.': continue
            if m == 'k':
                r = mat['o']; rname = r[0] if isinstance(r, tuple) else r; col = ICON_RAMPS[rname][0]
            else:
                r = mat[SLOT_OF.get(m, m)]
                rname, shift = r if isinstance(r, tuple) else (r, 0)
                if s == '.': idx = 1 + ((x + y) & 1)
                elif m == 'o': idx = int(s)                             # outlines never shift
                else: idx = max(2, min(6, int(s) + shift))
                col = ICON_RAMPS[rname][idx]
            px[x, y] = col
    return img

def build(rarity):
    """-> {'outer': 64x32 humanoid layer, 'inner': 64x32 humanoid_leggings layer}"""
    spec = RARITIES[rarity]
    lay = spec['layout']()
    out = {}
    for layer in ('outer', 'inner'):
        img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
        for x, y, face in lay[layer]:
            paint(img, x, y, face, spec['mat'])
        out[layer] = img
    return out

if __name__ == '__main__':
    import os, sys
    dest = sys.argv[1] if len(sys.argv) > 1 else 'out'
    for r in RARITY_ORDER:
        layers = build(r)
        os.makedirs(f'{dest}/entity/equipment/humanoid', exist_ok=True)
        os.makedirs(f'{dest}/entity/equipment/humanoid_leggings', exist_ok=True)
        layers['outer'].save(f'{dest}/entity/equipment/humanoid/bulwark_{r}.png')
        layers['inner'].save(f'{dest}/entity/equipment/humanoid_leggings/bulwark_{r}.png')
        os.makedirs(f'{dest}/item', exist_ok=True)
        for p in PIECES:
            icon(r, p).save(f'{dest}/item/bulwark_{r}_{p}.png')
        print('wrote', r)

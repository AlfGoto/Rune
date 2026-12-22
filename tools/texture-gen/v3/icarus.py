"""Icarus (Agility, design ticket #955): the last form of the Legendary Gale Tunic, and the wings of the Elytra Rune.

  item/icarus.png                          16x16 icon, animated (6 frames)
  entity/equipment/humanoid/icarus.png     worn chestplate, 64x32, same layout as the armor lines
  entity/equipment/wings/icarus.png        feathered wings, 64x32, vanilla elytra layout
  entity/equipment/wings/elytra_rune.png   lilac membrane wings, for any other Rune chestplate

Same colours as Gale Legendary (white, breeze blue, gold) plus wax (cream) and sun-burnt feather tips (amber).
Same map format as bulwark.py (MATERIAL | SHADE): P feather, Q leather, T gold, A burnt tip, W wax, l belt, b buckle.
Needs no vanilla assets. Export: export_all.py agility
"""
from PIL import Image
import gale  # noqa: F401  (adds the 'white' and 'breeze' ramps)
from bulwark import Face, fill, paint, ramp, RAMPS

RAMPS.update({
    'wax':   ramp('7a4e1c', 'b98238', 'e0b060', 'f3d08a', 'fbe6b4', 'fff6dc'),
    'burnt': ramp('6b2408', 'a33e0c', 'd4640f', 'ee8a1e', 'f9b23e', 'fdd877'),
    'lilac': ramp('3f3a55', '5a5472', '7a7494', 'b4aecc', 'd2cde4', 'f0edfa'),
})
MAT = dict(P='white', Q='breeze', T='gold', A='burnt', W='wax', leather=('breeze', -2), buckle='gold')
FRAMES, FRAMETIME = 6, 5


# ------------------------------------------------------------------ worn chestplate
def worn():
    """Body and arms only. Gold harness crossed over the leather, feathers on the shoulders and the hem,
    and on the back the two gold mounts of the wings, their wax melting."""
    side = Face('''
        .... | ....
        .... | ....
        .... | ....
        QQQQ | 3333
        QQQQ | 3333
        QQQQ | 2332
        TTTT | 3443
        llll | 3333
        PPPP | 5353
        PPPP | 4242
        APAP | 4253
        .A.A | .4.4''')
    front = Face('''
        TQQ..QQT | 544..434
        TTQQQQTT | 45433343
        QTTQQTTQ | 44543432
        QQTTTTQQ | 34454332
        QQQTTQQQ | 33354332
        QQTTTTQQ | 33543432
        TTTQQTTT | 45433343
        lllbblll | 33354333
        PPPPPPPP | 53535353
        PPPPPPPP | 42424242
        PAPAPAPA | 53434353
        A.A.A.A. | 4.4.4.4.''')
    back = Face('''
        QQQQQQQQ | 34444443
        QTTQQTTQ | 35433543
        QTTQQTTQ | 35433543
        QTWQQTTQ | 34533433
        TQWQQQQT | 42433234
        TTQQQQTT | 34322343
        QTTTTTTQ | 23444432
        llllllll | 33333333
        PPPPPPPP | 53535353
        PPPPPPPP | 42424242
        PAPAPAPA | 53434353
        A.A.A.A. | 4.4.4.4.''')
    # arm: outer | front | inner | back. Two rows of feathers, bare arm, gold-edged bracer
    arm = Face('''
        PPPP PPPP PPPP PPPP | 5555 5544 3333 4455
        PPPP PPPP .... PPPP | 5353 5353 .... 3535
        TPTP TPT. .... .PTP | 4544 443. .... .444
        PPPP PPP. .... .PPP | 3535 353. .... .353
        PAPA PA.. .... ..PA | 5454 54.. .... ..54
        A.A. A... .... ..A. | 4.4. 4... .... ..4.
        .... .... .... .... | .... .... .... ....
        .... .... .... .... | .... .... .... ....
        TTTT TTTT TTTT TTTT | 5454 5443 2222 3444
        QQQQ QQQQ QQQQ QQQQ | 4443 4332 2222 2334
        TTTT TTTT TTTT TTTT | 3433 3332 1111 2333
        .... .... .... .... | .... .... .... ....''')
    top = Face(mat=['TQQ..QQT'] * 4, shade=['544..445'] * 4)
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    for x, y, face in [(16, 20, side + front + side.mirror() + back), (20, 16, top),
                       (40, 20, arm), (44, 16, fill(4, 4, 'P', 5))]:
        paint(img, x, y, face, MAT)
    return img


# ------------------------------------------------------------------ wings (vanilla elytra layout)
# One wing, both are the same texture mirrored. x = 0 is the leading edge (on top in flight), x = 9 the trailing
# edge; y = 0 is the shoulder, y = 19 the tip. Like vanilla, only the outer face (36, 2) and the edges are painted.
# Inner feathers are clean white; the outer ones, closer to the sun, are burnt.
FEATHER_WING = Face('''
    TTPPP..... | 43232.....
    TTPPPP.... | 543435....
    TTPPPPP... | 5443433...
    TWPPPPPP.. | 54432354..
    TWPPPPPP.. | 55443443..
    TTPPPPPPP. | 543432232.
    TTPPPPPPP. | 544453554.
    TTPPPPPPPP | 5445434432
    TTPPPPPP.. | 43433322..
    TWPPPPPPPP | 5444535555
    TWWPPPPPPA | 5544434443
    TWPPPPPP.. | 54343322..
    TTPPPPPPPA | 5445445554
    TTPPPPPPAA | 5444343432
    TTPPPPP... | 5343322...
    TTPPPPPPAA | 5445455543
    TTPPPPPAA. | 544344432.
    .TPPPP.... | .43322....
    .TTPPPPPAA | .544455543
    ..TPPPAAA. | ..4344432.''')


def _membrane():
    """Vanilla elytra outline. Ribs run from the leading edge back to the tip; the skin gets lighter outwards."""
    left = [0] * 16 + [1, 1, 2, 3]                           # first and last painted column of each row
    right = [4, 6, 7, 8, 8] + [9] * 11 + [9, 8, 8, 7]
    ribs = [-3, 2, 7, 12]                                    # the row where each rib leaves the leading edge
    mat, shade = [], []
    for y in range(20):
        m, s = '', ''
        for x in range(10):
            if not left[y] <= x <= right[y]:
                m, s = m + '.', s + '.'
                continue
            skin = 2 if y < 2 + (x < 3) else 3 if y < 9 + (x < 5) else 4
            rib = y - round(x * 0.7)
            tone = 5 if x == right[y] or y == 19 else skin - 1 if x == 0 or rib in ribs else skin
            m, s = m + 'L', s + str(tone)
        mat.append(m)
        shade.append(s)
    return Face(mat=mat, shade=shade)


MEMBRANE_WING = _membrane()


def wings(face, mat, edge):
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    paint(img, 36, 2, face, mat)
    for y in range(20):                                    # leading edge, 2 px thick
        if face.mat[y][0] != '.':
            paint(img, 34, 2 + y, Face(mat=[edge * 2], shade=['32']), mat)
    n = sum(m != '.' for m in face.mat[0])
    paint(img, 34 - n, 0, fill(n, 2, edge, 2), mat)        # the shoulder end
    return img


def icarus_wings():
    return wings(FEATHER_WING, MAT, 'T')


def elytra_rune_wings():
    return wings(MEMBRANE_WING, {'L': 'lilac'}, 'L')


# ------------------------------------------------------------------ icon
ICON_KEY = {
    'o': '191937', 'u': '4f566b', 'W': 'ffffff', 'w': 'eaecef', 's': 'd3d7dd', 'z': 'b6bbc4',
    'L': 'a8aeea', 'P': '7f86d6', 'D': '5b60b5', 'n': '40428a',
    'H': 'fdf79a', 'G': 'f6d83c', 'g': 'e2ab1c', 'd': 'b8811a', 'a': 'ee8a1e', 'b': 'd4640f', 'x': 'fbe6b4',
}
ICON = '''
    .uu..........uu.
    uWWu........uWwu
    uWWWu......uWWwu
    uwWWuoo..oouWwsu
    uWwWgGLooPGgwWwu
    uwWoGGLLLPGgowsu
    uWsoLgGLPGgPoWzu
    uwWoLPgGGgPDowsu
    uasoLPGgGPPDosau
    .uwoPGgPDgGDowu.
    .uaoGgPPDDgdoau.
    ..uonnnGgnnnou..
    ...oWsWsWswzo...
    ...owswswszzo...
    ....oaoaoaoo....
    ................'''.split()
HARNESS = [(4, 5), (6, 6), (7, 7), (9, 9), (10, 10)]            # the glint runs down one strap
DROPS = {1: (1, 11), 2: (1, 12), 3: (1, 14), 4: (14, 11), 5: (14, 13)}   # wax drips off the wings


def _hx(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def icon():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ICON):
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, y), _hx(ICON_KEY[c]))
    return img


def icon_frames():
    """Frame 0 = the still. Then a sun glint runs down the harness and a drop of wax falls from each wing."""
    still = icon()
    frames = [still]
    for i in range(1, FRAMES):
        f = still.copy()
        f.putpixel(HARNESS[i - 1], (255, 255, 255, 255))
        if still.getpixel(DROPS[i])[3] == 0:
            f.putpixel(DROPS[i], _hx(ICON_KEY['x']))
        frames.append(f)
    return frames

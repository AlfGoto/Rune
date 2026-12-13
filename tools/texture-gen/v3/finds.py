"""Finds (Excavation + the 2 Woodcutting ones, tinted from vanilla): 9 hand-drawn 16x16 item icons (minecraft:item/generated, no rarity border).

Each icon is a fill drawn on a 16x16 grid with ramp letters; the 1px outline is added automatically
(8-neighbour) so shapes stay clean on diagonals. Ramps come from palettes.py (vanilla samples)."""
import math
from pix import Pix, darken, hx, block
from palettes import R


def build(rows, key, outline):
    """rows: 16 strings; '.' empty, other chars looked up in `key`. Adds the outline around the fill."""
    p = Pix().grid(rows, key)
    fill = {(x, y) for y in range(16) for x in range(16) if p.get(x, y)[3]}
    for x, y in fill:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                q = (x + dx, y + dy)
                if q not in fill and 0 <= q[0] < 16 and 0 <= q[1] < 16:
                    p.set(q[0], q[1], outline)
    return p


def ramp_key(a, b=None, c=None):
    k = {'d': R(a)[0], 'm': R(a)[1], 'l': R(a)[2], 'h': R(a)[3], 'k': hx('181818')}
    if b:
        k.update({'D': R(b)[0], 'M': R(b)[1], 'L': R(b)[2], 'H': R(b)[3]})
    if c:
        k.update({'1': R(c)[0], '2': R(c)[1], '3': R(c)[2], '4': R(c)[3]})
    return k


def _rows(p):
    return p


def ancient_bone():
    p = Pix()
    s = R('sand'); st = R('dirt')
    cells = {}
    for x in range(3, 13):  # shaft, 3 wide diagonal
        for d in (14, 15, 16):
            y = d - x
            if 1 <= y <= 14:
                cells[(x, y)] = s[3] if d == 14 else s[2] if d == 15 else s[1]
    for bx, by in ((11, 1), (13, 3), (1, 11), (3, 13)):  # four knobs, 2x2 each
        for dx in (0, 1):
            for dy in (0, 1):
                cells[(bx + dx, by + dy)] = s[3] if (dx, dy) == (0, 0) else s[2] if dx + dy == 1 else s[1]
    for q in ((6, 8), (9, 5), (7, 7)):  # yellowed stains / cracks
        cells[q] = st[2]
    cells[(12, 2)] = s[1]; cells[(13, 4)] = s[1]
    for q, c in cells.items():
        p.set(*q, c)
    return outline_all(p, darken(R('bone_item')[0], 0.55))


def outline_all(p, outline):
    fill = {(x, y) for y in range(16) for x in range(16) if p.get(x, y)[3]}
    for x, y in fill:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                q = (x + dx, y + dy)
                if q not in fill and 0 <= q[0] < 16 and 0 <= q[1] < 16:
                    p.set(q[0], q[1], outline)
    return p


def seashell():
    p = Pix(); sh = R('shell'); c = R('sand')
    cx, cy = 7.0, 8.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            if dx * dx + dy * dy <= 5.6 ** 2:
                f = (dx + dy) / 8.0  # light from the top-left
                p.set(x, y, c[3] if f < -0.45 else sh[3] if f < 0.1 else c[1] if f < 0.45 else sh[2])
    for x, y in ((11, 4), (12, 3), (12, 4), (13, 3), (13, 2), (11, 3), (12, 2)):  # the spire, top-right
        p.set(x, y, sh[3] if x + y < 15 else c[1])
    p.put([(13, 1), (14, 2), (14, 1)], c[1])
    t = 0.0
    while t < 14.5:  # spiral groove from the centre out
        r = 0.45 * t + 0.4
        x, y = round(cx + r * math.cos(t * 0.9 + 2.2)), round(cy + r * math.sin(t * 0.9 + 2.2))
        if 0 <= x < 16 and 0 <= y < 16 and p.get(x, y)[3]:
            p.set(x, y, sh[2])
        t += 0.35
    p.put([(4, 12), (5, 12), (4, 13), (5, 13)], sh[0])  # the mouth, bottom-left
    return outline_all(p, darken(sh[0], 0.7))


def raw_nugget():
    rows = [
        '................',
        '................',
        '................',
        '.......hhh......',
        '.....hhhllh.....',
        '....hllllmlmh...',
        '...hllmlllmmlh..',
        '..hllmllhllmmm..',
        '..lllllmlllmmm..',
        '..lmllllllmmmd..',
        '...mmlmmmlmmdd..',
        '....mmmmmmmdd...',
        '.....dmmmddd....',
        '................',
        '................',
        '................']
    p = build(rows, ramp_key('raw_gold'), darken(R('raw_gold')[0], 0.6))
    for q in ((6, 6), (10, 9), (5, 8)):  # iron-coloured ore flecks: it is raw, not refined
        p.set(*q, R('iron')[0])
    return p


def truffle():
    rows = [
        '................',
        '................',
        '.....ml...lm....',
        '....mhlmllmlm...',
        '...mhlmmlmmllm..',
        '..mlmmdmmlmmmlm.',
        '..mmlmmmmdmmmmd.',
        '..mdmmlmmmmldmd.',
        '..mmmmmmdmmmmmd.',
        '...dmmlmmmlmmd..',
        '...ddmmmdmmddd..',
        '....dddmmddd....',
        '.....ddddddd....',
        '................',
        '................',
        '................']
    k = {'d': R('soul_sand')[0], 'm': R('soul_sand')[1], 'l': R('soul_sand')[2], 'h': R('dirt')[3]}
    p = build(rows, k, hx('15100c'))
    for q in ((5, 4), (8, 4), (11, 6), (4, 7), (7, 9)):  # pale veining of a truffle
        p.set(*q, R('dirt')[2])
    return p


def amber():
    rows = [
        '................',
        '................',
        '.....hhhhh......',
        '...hhllllllh....',
        '..hlllllllllm...',
        '..hllllllllllm..',
        '.hllllllllllmm..',
        '.hllllllllllmm..',
        '.hllllllllmmmd..',
        '.hlllllllmmmdd..',
        '..lllllmmmmmdd..',
        '..mmmmmmmmmdd...',
        '...mmmmmmmddd...',
        '....dddddddd....',
        '................',
        '................']
    a = R('amber')
    k = {'d': a[0], 'm': a[1], 'l': a[2], 'h': a[3]}
    p = build(rows, k, darken(a[0], 0.55))
    k = hx('2a1608')
    p.put([(6, 6), (7, 7), (8, 7), (9, 8)], k)  # trapped insect: body ...
    p.put([(7, 5), (8, 5), (9, 6)], a[3])  # ... and wings
    p.set(5, 7, k); p.set(10, 7, k)  # legs
    return p


def fulgurite():
    s = R('sand')
    p = Pix()
    trunk = [(3, 13), (4, 12), (5, 11), (6, 10), (7, 9), (8, 8), (9, 7), (10, 6), (11, 5), (12, 4)]
    fork = [(8, 9), (8, 10), (8, 11), (9, 12), (10, 13), (7, 7), (6, 6), (5, 6), (4, 5), (10, 8), (11, 9), (12, 9), (13, 10), (13, 3), (14, 2)]
    for q in trunk + fork:
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            if q in trunk or (dx, dy) == (0, 0):
                p.set(q[0] + dx, q[1] + dy, s[2])
    for q in trunk:
        p.set(q[0], q[1], s[3]); p.set(q[0] + 1, q[1] + 1, s[0])  # glassy highlight, shaded far side
    for q in fork:
        p.set(*q, s[3])
    p.put([(3, 13), (3, 14)], hx('3a2f1c'))  # hollow tube opening at the base
    return outline_all(p, darken(s[0], 0.5))


def frost_crystal():
    rows = [
        '................',
        '.......hh.......',
        '......hhlh......',
        '......hlll......',
        '.....hhllll.....',
        '.....hllllm.....',
        '....hhlllmmm....',
        '....hllllmmm....',
        '....hlllmmmd....',
        '....hllmmmmd....',
        '.....lmmmmdd....',
        '.....mmmmddd....',
        '......mmddd.....',
        '......mddd......',
        '.......dd.......',
        '................']
    r = R('packed_ice'); sn = R('snowball')
    k = {'d': r[0], 'm': r[1], 'l': r[2], 'h': sn[3]}
    p = build(rows, k, darken(r[0], 0.5))
    p.put([(7, 5), (7, 6), (6, 7), (6, 8)], sn[2])  # a lit facet edge
    p.put([(9, 8), (9, 9), (8, 10)], R('blue_ice')[0])  # a dark facet edge
    return p


def fossil():
    st = R('cobble'); b = R('bone_item')
    rows = [
        '................',
        '..dddddddddddd..',
        '.dmmlllllllmmmd.',
        '.dmllllllllllmd.',
        '.dmlllllllllllm.',
        '.dllllllllllllm.',
        '.dlllllllllllmd.',
        '.dllllllllllmmd.',
        '.dlllllllllmmmd.',
        '.dmllllllllmmmd.',
        '.dmmllllllmmmdd.',
        '.dmmmllllmmmddd.',
        '..dddmmmmdddd...',
        '................',
        '................',
        '................']
    k = {'d': st[0], 'm': st[1], 'l': st[2], 'h': st[3]}
    p = build(rows, k, darken(st[0], 0.45))
    spiral = [(8, 7), (9, 7), (9, 8), (9, 9), (8, 10), (7, 10), (6, 10), (5, 9), (5, 8), (5, 7), (5, 6), (6, 5), (7, 5), (8, 5),
              (9, 5), (10, 5), (11, 6), (11, 7), (11, 8), (11, 9), (11, 10), (10, 11)]
    for i, q in enumerate(spiral):  # an ammonite: bone-coloured coil, ribs every other pixel
        p.set(*q, b[3] if i % 2 == 0 else b[1])
    p.set(8, 8, b[0])
    return p


def crystallized_soul():
    rows = [
        '................',
        '.........hh.....',
        '........hhl.....',
        '.......hhll.....',
        '.......hlll.....',
        '......hhllm.....',
        '.....hhlllmm.hh.',
        '....hhllllmmhhl.',
        '....hllllmmmhll.',
        '....hlllmmmmlll.',
        '....hllmmmmmmlm.',
        '.....lmmmmmmmm..',
        '.....mmmmmmmd...',
        '......mmmmddd...',
        '.......dddd.....',
        '................']
    s = R('soul')
    k = {'d': s[0], 'm': s[1], 'l': s[2], 'h': s[3]}
    p = build(rows, k, darken(s[0], 0.5))
    p.put([(8, 9), (8, 10), (9, 8)], hx('ffffff'))  # the glowing core
    return p


def golden(vanilla_name):
    """Golden seed: the vanilla seed texture, tinted onto the gold ramp (no new shape, no hand drawing)."""
    def draw():
        from pix import item
        g = R('gold')
        return Pix(img=item(vanilla_name)).tint_ranked([g[0], g[1], g[2], g[3]])
    return draw


def golden_log():
    """The oak log, tinted gold: bark body + a lighter end face on top (docs/jobs/woodcutting.md, Finds)."""
    g = R('gold')
    bark = Pix(img=block('oak_log').crop((3, 0, 13, 16))).tint_ranked(g)
    p = Pix()
    p.blit(bark.__class__(img=bark.im.crop((0, 0, 10, 11))), 3, 4)  # body
    top = Pix(img=block('oak_log_top').crop((3, 3, 13, 9))).tint_ranked(g)
    for y in range(6):  # an ellipse end face
        for x in range(10):
            dx, dy = (x - 4.5) / 5.0, (y - 2.5) / 3.0
            if dx * dx + dy * dy <= 1.0:
                p.set(x + 3, y + 1, top.get(x, y))
    for y in range(11):  # round the bottom edge of the body
        for x in range(10):
            dx, dy = (x - 4.5) / 5.0, (y - 5.0) / 3.5
            if y > 5 and dx * dx + dy * dy > 1.0:
                p.set(x + 3, y + 4, (0, 0, 0, 0))
    return outline_all(p, darken(g[0], 0.55))


def golden_sapling():
    """The oak sapling, tinted gold."""
    g = R('gold')
    p = Pix(img=block('oak_sapling')).tint_ranked(g)
    return outline_all(p, darken(g[0], 0.55))


FINDS = {
    'ancient_bone': ancient_bone, 'seashell': seashell, 'raw_nugget': raw_nugget, 'truffle': truffle,
    'amber': amber, 'fulgurite': fulgurite, 'frost_crystal': frost_crystal, 'fossil': fossil,
    'crystallized_soul': crystallized_soul, 'golden_log': golden_log, 'golden_sapling': golden_sapling,
    # Farming Finds (D12): the golden seeds, a gold tint of each vanilla seed
    'golden_wheat_seeds': golden('wheat_seeds'),
    'golden_beetroot_seeds': golden('beetroot_seeds'),
    'golden_pumpkin_seeds': golden('pumpkin_seeds'),
    'golden_melon_seeds': golden('melon_seeds'),
    'golden_torchflower_seeds': golden('torchflower_seeds'),
    'golden_pitcher_pod': golden('pitcher_pod'),
}

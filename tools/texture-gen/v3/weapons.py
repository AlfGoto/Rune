"""Combat & Archery weapons (docs/jobs/combat-archery.md): swords and bows, on the vanilla 26.x templates.

Same idea as tools.py: one declarative line per weapon, the fanciness ladder of docs/art-direction.md.
  sword  = iron_sword: blade (x - y >= -2), guard (vanilla 6b6b6b / 969696), handle (stick shades), pommel (x <= 2, y >= 13)
  bow    = bow + bow_pulling_0..2: limbs (stick shades), grip (6b6b6b / 969696), string (444444), tips (limb ends),
           the nocked arrow of the pulling frames stays vanilla.
"""
import os
from pix import Pix, item, hx, darken, lighten
from palettes import R, _lit, _cache
from kit import STICK

# extra ramps (hand-picked)
_lit('storm_string', '2b6f9e', '5fb3e6', 'a8e4ff', 'ffffff')
_lit('ruby', '5a0a14', 'a01a2a', 'e0303f', 'ff8a90')
_lit('scope_brass', '6a3d12', 'a0602a', 'd08a3c', 'f0b860')

BLADE_COL = {'ffffff': 3, 'd8d8d8': 2, 'bebebe': 1}
GUARD_COL = {'969696': 1, '6b6b6b': 0}
DARK = '181818'


def _k(c):
    return '%02x%02x%02x' % c[:3]


def _stick(p, x, y, mat, flat=False):
    r = R(mat)
    idx = [0, 1, 1, 2] if flat else [0, 1, 2, 3]
    i = STICK.get(_k(p.get(x, y)), 0)
    p.set(x, y, darken(r[0], 0.5) if i == 0 and not flat else r[idx[i]])


# ---------------------------------------------------------------- swords
SWORD_POMMEL = [(x, y) for y in range(13, 16) for x in range(0, 3)]
SWORD_GEM = (6, 9)          # where the guard crosses the blade
SWORD_FULLER = [(13, 2), (12, 3), (11, 4), (10, 5), (9, 6), (8, 7)]  # the blade's mid line (bebebe)


def sword_base(blade, guard, handle='stick', pommel=None, handle_flat=False):
    p = Pix(img=item('iron_sword'))
    b, g = R(blade), R(guard)
    po = R(pommel or guard)
    for x, y, c in list(p.pixels()):
        k = _k(c)
        if k in STICK and (x, y) not in SWORD_POMMEL:
            if handle != 'stick':
                _stick(p, x, y, handle, handle_flat)
            continue
        if (x, y) in SWORD_POMMEL:
            if k == '444444':
                p.set(x, y, darken(po[0], 0.5))
            elif k != DARK:
                p.set(x, y, po[1])
            continue
        if k in GUARD_COL:
            p.set(x, y, g[GUARD_COL[k] + 1])
        elif k == '444444':
            p.set(x, y, darken(b[0], 0.5) if x - y >= -2 else darken(g[0], 0.5))
        elif k in BLADE_COL:
            p.set(x, y, b[BLADE_COL[k]])
    return p


def sword(rarity, blade, *, guard=None, handle=None, gem='diamond', band=None, pommel_gem='diamond', edge=None):
    if rarity == 'common':
        p = sword_base(blade, guard or 'oak', 'stick')
        p.set(*SWORD_GEM, R('string')[2])  # string lashing where blade meets guard
    elif rarity == 'uncommon':
        p = sword_base(blade, guard or 'iron', handle or 'leather', 'iron')
    elif rarity == 'rare':
        p = sword_base(blade, guard or 'gold', handle or 'leather', 'iron', handle_flat=bool(handle))
        p.set(*SWORD_GEM, R(gem)[2])
        _sharp(p, edge or blade)
    else:  # epic, legendary
        leg = rarity == 'legendary'
        p = sword_base(blade, guard or 'gold', handle or 'dark_handle', 'gold' if leg else 'netherite')
        _wide(p, blade)
        if band:
            for x, y in SWORD_FULLER:
                p.set(x, y, R(band)[2 if blade == 'obsidian' else 1])
        p.set(*SWORD_GEM, R(gem)[2])
        _sharp(p, edge or blade)
        if leg:
            g = R('gold')
            p.set(1, 14, R(pommel_gem)[2])
            # flared guard tips and a gold ricasso
            p.set(1, 6, darken(g[0], 0.5)); p.set(2, 5, g[3]); p.set(1, 5, darken(g[0], 0.5))
            p.set(10, 13, darken(g[0], 0.5)); p.set(10, 14, g[2]); p.set(9, 14, darken(g[0], 0.5))
            p.set(7, 8, g[3]); p.set(8, 8, g[2])
    return p


def _sharp(p, mat):
    r = R(mat)
    p.set(15, 0, r[3]); p.set(14, 0, r[3]); p.set(15, 1, r[2])


def _wide(p, mat):
    """Epic+: the blade grows one pixel on its upper-left edge."""
    r = R(mat)
    edge = [(x, y) for x, y, c in list(p.pixels()) if x - y >= -1 and _k(c) not in STICK
            and not p.get(x - 1, y)[3] and y <= 7 and x >= 6]
    for x, y in edge:
        out = p.get(x, y)
        p.set(x, y, r[2])
        p.set(x - 1, y, out)


# ---------------------------------------------------------------- bows
BOW_FRAMES = ['bow', 'bow_pulling_0', 'bow_pulling_1', 'bow_pulling_2']
ARROW_COL = {'ffffff', 'b1b1b1', 'd8d8d8'}


def _is_arrow(frame, x, y, k):
    if frame == 'bow':
        return False
    return k in ARROW_COL or (k in ('281e0b', '896727') and x - y in (0, 1) and x >= 3)


def _is_tip(x, y):
    return (x >= 12 and y <= 3) or (x <= 2 and y >= 12)


def bow_frame(frame, rarity, limb, *, grip=None, tip=None, string='string', gem='diamond', band=None,
              curl=False, long=False, scope=False, filigree=False):
    p = Pix(img=item(frame))
    L, S = R(limb), R(string)
    G = R(grip or {'common': 'string', 'uncommon': 'leather'}.get(rarity, 'gold'))
    T = R(tip or {'common': 'flint', 'uncommon': 'iron', 'rare': 'gold', 'epic': 'netherite', 'legendary': 'gold'}[rarity])
    grip_px, limb_px = [], []
    for x, y, c in list(p.pixels()):
        k = _k(c)
        if _is_arrow(frame, x, y, k):
            continue
        if k in STICK:
            limb_px.append((x, y))
            if _is_tip(x, y):
                i = STICK[k]
                p.set(x, y, darken(T[0], 0.5) if i == 0 else T[min(3, i)])
            else:
                _stick(p, x, y, limb)
        elif k in GUARD_COL:
            grip_px.append((x, y))
            p.set(x, y, G[GUARD_COL[k] + 1])
        elif k == '444444':
            p.set(x, y, S[1] if string == 'string' else S[2])
    if rarity in ('rare', 'epic', 'legendary') and grip_px:
        gx, gy = sorted(grip_px, key=lambda c: (c[0] + c[1], c[0]))[len(grip_px) // 2]
        p.set(gx, gy, R(gem)[2])
    if band:  # two materials: the outer edge of each limb (outline side) gets a band colour
        B = R(band)
        for x, y in limb_px:
            if _is_tip(x, y):
                continue
            if not p.get(x - 1, y)[3] or not p.get(x, y - 1)[3]:
                if _k(p.get(x, y)) != _k(darken(L[0], 0.5)):
                    p.set(x, y, B[2])
    ends = _ends(limb_px)
    if curl or long:
        for (x, y), (dx, dy) in zip(ends, [(1, -1), (-1, 1)]):
            c = darken(T[0], 0.5)
            if long:
                p.set(x + dx, y + dy, T[2]); p.set(x + 2 * dx, y + 2 * dy, c)
            if curl:  # recurve: the tip bends back towards the string
                p.set(x + dx, y, T[2]) if dx > 0 else p.set(x, y + dy, T[2])
                p.set(x + dx, y + dy if dx < 0 else y + 1, c) if dx > 0 else p.set(x + 1, y + dy, c)
    if filigree:
        g = R('gold')
        for x, y in limb_px[::5]:
            if not _is_tip(x, y):
                p.set(x, y, g[2])
    if scope and grip_px:
        sx, sy = max(grip_px, key=lambda c: (c[0] - c[1], c[0]))
        Sc = R('scope_brass')
        for i, (dx, dy) in enumerate([(1, -1), (2, -2), (3, -3)]):
            if not _is_arrow(frame, sx + dx, sy + dy, _k(p.get(sx + dx, sy + dy))) or not p.get(sx + dx, sy + dy)[3]:
                p.set(sx + dx, sy + dy, Sc[2 - (i == 1)])
        p.set(sx + 3, sy - 3, R('echo')[3])  # the Echo Lens
    return p


def _ends(limb_px):
    top = max(limb_px, key=lambda c: (c[0] - c[1]))
    bot = min(limb_px, key=lambda c: (c[0] - c[1]))
    return [top, bot]


def bow(rarity, limb, **kw):
    return [bow_frame(f, rarity, limb, **kw) for f in BOW_FRAMES]


# ---------------------------------------------------------------- the list
# (file, display, rarity, kind, base material, options). Upgrade lines in docs/jobs/combat-archery.md.
SWORDS = [
    ('flint_sword', 'Flint Sword', 'common', 'flint', {}),
    ('bone_sword', 'Bone Sword', 'common', 'bone', {'guard': 'bone'}),
    ('ironbound_sword', 'Ironbound Sword', 'uncommon', 'iron', {}),
    ('tempered_blade', 'Tempered Blade', 'rare', 'diamond', {}),
    ('blaze_sword', 'Blaze Sword', 'rare', 'blaze', {'handle': 'bone_item', 'gem': 'flame', 'edge': 'flame'}),
    ('obsidian_blade', 'Obsidian Blade', 'epic', 'obsidian', {'band': 'crying', 'gem': 'crying'}),
    ('kingsblade', 'Kingsblade', 'legendary', 'iron', {'band': 'gold', 'gem': 'ruby', 'pommel_gem': 'diamond'}),
]
BOWS = [
    ('hunters_bow', "Hunter's Bow", 'common', 'spruce', {}),
    ('recurve_bow', 'Recurve Bow', 'uncommon', 'spruce', {'curl': True}),
    ('longbow', 'Longbow', 'rare', 'dark_oak', {'long': True}),
    ('scoped_bow', 'Scoped Bow', 'rare', 'birch', {'gem': 'echo', 'scope': True}),
    ('storm_bow', 'Storm Bow', 'epic', 'dark_handle', {'long': True, 'band': 'copper_oxidized', 'gem': 'breeze',
                                                        'string': 'storm_string'}),
    ('skypiercer', 'Skypiercer', 'legendary', 'dark_handle', {'long': True, 'band': 'copper_oxidized', 'gem': 'diamond',
                                                             'string': 'star', 'filigree': True}),
]


def build_all():
    out = {}
    for fid, _, rar, mat, kw in SWORDS:
        out[fid] = sword(rar, mat, **kw)
    for fid, _, rar, mat, kw in BOWS:
        for f, p in zip(BOW_FRAMES, bow(rar, mat, **kw)):
            out[fid + f[3:]] = p  # hunters_bow, hunters_bow_pulling_0..2
    return out


def render(outdir):
    for k, p in build_all().items():
        p.save(os.path.join(outdir, f'{k}.png'))


if __name__ == '__main__':
    from pix import OUT
    render(os.path.join(OUT, 'weapons'))

"""Rune item textures, built from stacked layers (all 16x16, same canvas):

  layer0  base/<rarity>.png        the rune stone, one per Rarity
  layer1  logo/<rune>.png          the engraved symbol, one per Rune (variants share it)
  layer2  socket/<variant>.png     only for variant Runes (the Protections): the material in the socket
  layer3  rank/<n>[_max].png       Roman numeral Rank, I..XX; gold when the Rune is at its Max Rank

A Rune at a Rank is just `item/generated` with those layers, so no per-Rank PNG is ever drawn.
"""
import os
from pix import Pix, OUT, hx, darken, lighten, block, ramp_from
from palettes import R, _cache
import cursed

# extra ramps for variants
for _n, _src in [('lapis', 'lapis_block'), ('dripstone', 'dripstone_block'), ('snow', 'snow')]:
    _cache[_n] = ramp_from(block(_src), 4, lo=0.1, hi=0.98)

# -- layer 0: bases -------------------------------------------------------------
# tablet: outline x2..13 / y1..14, rounded corners, inner bevel (top-left light, bottom-right dark)
def _tablet(body, rim=None, outline=None):
    p = Pix()
    d, m, l, h = R(body)
    o = outline or darken(d, 0.45)
    rd, rm, rl, rh = R(rim) if rim else (d, m, l, h)
    for y in range(1, 15):
        for x in range(2, 14):
            if (x, y) in [(2, 1), (13, 1), (2, 14), (13, 14)]:
                continue
            if x in (2, 13) or y in (1, 14):
                c = o
            elif y == 2 or x == 3:
                c = rh if (y == 2 and x == 3) else rl
            elif y == 13 or x == 12:
                c = rd
            else:
                c = m
            p.set(x, y, c)
    # worn-stone speckles near the edges only (keeps the logo area clean)
    for x, y in [(4, 12), (10, 3), (11, 11), (4, 4), (9, 12)]:
        p.set(x, y, l if (x + y) % 2 else d)
    return p


def _corners(p, mat, size=2):
    d, m, l, h = R(mat)
    o = darken(d, 0.45)
    for cx, cy, sx, sy in [(2, 1, 1, 1), (13, 1, -1, 1), (2, 14, 1, -1), (13, 14, -1, -1)]:
        pts = [(cx + sx, cy), (cx + 2 * sx, cy), (cx, cy + sy), (cx, cy + 2 * sy)]
        p.put(pts, o)
        p.set(cx + sx, cy + sy, l if sy > 0 else m)
        if size > 2:
            p.set(cx + 2 * sx, cy + sy, m)
            p.set(cx + sx, cy + 2 * sy, m)
    return p


def _gem_top(p, gem='diamond', setting='gold'):
    gd, gm, gl, gh = R(setting)
    p.put([(6, 1), (9, 1)], darken(gd, 0.45))
    p.put([(6, 2), (9, 2)], gm)
    e = R(gem)
    p.set(7, 1, e[3]); p.set(8, 1, e[2]); p.set(7, 2, e[1]); p.set(8, 2, e[0])
    return p


def base(rarity):
    if rarity == 'common':
        return _tablet('stone')
    if rarity == 'uncommon':
        return _corners(_tablet('stone'), 'copper')
    if rarity == 'rare':
        return _gem_top(_corners(_tablet('deepslate'), 'gold'))
    if rarity == 'epic':
        return _corners(_tablet('obsidian', rim='crying'), 'netherite', 3)
    if rarity == 'legendary':
        g = R('gold')
        p = _tablet('netherite', rim='gold', outline=darken(g[0], 0.5))
        _corners(p, 'gold', 3)
        p.put([(6, 1), (9, 1)], darken(g[0], 0.5))
        p.put([(7, 1), (8, 1)], g[3])  # gold cap, no gem
        p.put([(7, 0), (8, 0)], g[2])  # finial
        return p
    raise ValueError(rarity)


RARITIES = ['common', 'uncommon', 'rare', 'epic', 'legendary']

# -- Legendary magic: animated sparkles (item textures can animate with a .mcmeta) ----
# Each sparkle: (x, y, start frame). Life over 6 frames: dot, plus, big plus, plus, dot, off.
SPARKLES = [(1, 4, 0), (14, 9, 2), (12, 0, 4), (0, 11, 6), (15, 2, 8), (3, 15, 10), (11, 15, 1), (14, 13, 7)]
FRAMES, FRAMETIME = 12, 2
_LIFE = ['dot', 'plus', 'big', 'plus', 'dot']


def _sparkle(p, x, y, stage):
    core, arm, tip = hx('fffbe0'), hx('f2d36b'), hx('b58cff')
    if stage == 'dot':
        p.set(x, y, arm)
    elif stage == 'plus':
        p.set(x, y, core)
        for dx, dy in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
            if not p.get(x + dx, y + dy)[3]:
                p.set(x + dx, y + dy, tip)
    elif stage == 'big':
        p.set(x, y, core)
        for dx, dy in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
            if not p.get(x + dx, y + dy)[3]:
                p.set(x + dx, y + dy, arm)
            if not p.get(x + 2 * dx, y + 2 * dy)[3]:
                p.set(x + 2 * dx, y + 2 * dy, tip)


def legendary_frames():
    frames = []
    for f in range(FRAMES):
        p = base('legendary')
        for x, y, start in SPARKLES:
            age = (f - start) % FRAMES
            if age < len(_LIFE):
                _sparkle(p, x, y, _LIFE[age])
        frames.append(p)
    return frames


def animated_base(rarity):
    """Static frame used in previews (frame 0) for Legendary; plain base otherwise."""
    return legendary_frames()[0] if rarity == 'legendary' else base(rarity)


# -- layer 1: logos -------------------------------------------------------------
# 8x8 grids drawn at x4..11 / y3..10.  H highlight, X light, D mid (primary ramp);
# h / x / d same on the secondary ramp; S = socket cell (layer 2 fills it).
# A 1px engraving shadow is added below-right of every logo pixel.
LX, LY = 4, 3

RUNES = {
    # id: (name, rarity, max rank or None for no cap, primary, secondary, grid)
    # ---- Mining
    'efficiency': ('Efficiency', 'common', 5, 'candle', None, [
        '.....HX.', '....HX..', '...HX...', '..HXXXX.', '....XD..', '...XD...', '..XD....', '.XD.....']),
    'unbreaking': ('Unbreaking', 'uncommon', 4, 'iron', None, [
        'HHHHHHXD', 'HXXXXXXD', 'HXXHHXXD', 'HXXHHXXD', '.HXXXXD.', '.HXXXXD.', '..HXXD..', '...XD...']),
    'fortune': ('Fortune', 'uncommon', 3, 'emerald', None, [
        '.HX..HX.', 'HXXX.XXD', 'HXXXXXXD', '..XXXX..', '..XXXX..', 'HXXXXXXD', 'HXXD.XXD', '.XD..XD.']),
    'magnet': ('Magnet', 'uncommon', 1, 'redstone', 'iron', [
        '.HXXXXD.', 'HXXXXXXD', 'HXD..HXD', 'HXD..HXD', 'HXD..HXD', 'HXD..HXD', 'hxd..hxd', 'hxd..hxd']),
    'ore_sense': ('Ore Sense', 'uncommon', 3, 'soul', 'sculk', [
        '........', '..HXXX..', '.HX..XD.', 'HX.hx.XD', 'HX.xd.XD', '.XX..XD.', '..XXXD..', '........']),
    'deepstride': ('Deepstride', 'uncommon', None, 'soul', None, [
        '...HX...', '...HX...', '...HX...', '...HX...', 'HXXHXXXD', '.HXXXXD.', '..HXXD..', '...XD...']),
    'smelt': ('Smelt', 'rare', 2, 'flame', None, [
        '...H....', '...HX...', '..HXX.H.', '..HXXDX.', '.HXHXXXD', '.HXHHXXD', '.HXHHXXD', '..XXXXD.']),
    'cache_hunter': ('Cache Hunter', 'rare', 2, 'gold', None, [
        '.HXXD...', 'HX..XD..', 'HX..XD..', '.XXXD...', '..XD....', '..XXD...', '..XD....', '..XXD...']),
    'recharge': ('Recharge', 'common', 5, 'diamond', None, [  # a circular arrow: the cooldown winding back
        '..HXXXH.', '.HX..XXX', 'HX....XD', 'HX......', 'XD......', 'XD....XD', '.XD..XD.', '..XDDD..']),
    'ore_dash': ('Ore Dash', 'rare', 3, 'breeze', None, [
        '....H...', 'HX..HX..', '...HXXX.', 'HXXXXXXD', '...XXXD.', 'HX..XD..', '....D...', '........']),
    'blast_mine': ('Blast Mine', 'epic', 3, 'redstone', 'flame', [
        'H..H..X.', '.H.hx.D.', '..hxxd..', 'HhxHxxdD', '..xxxd..', '.X.xd.D.', 'X..D..D.', '........']),
    'ore_bloom': ('Ore Bloom', 'epic', 5, 'pink_petals', 'leaves_green', [
        '...HX...', '.HXhxXD.', '.HXxdXD.', '...XD...', '...d....', '.h.d.h..', '..dd.d..', '...d....']),
    'silk_touch': ('Silk Touch', 'epic', 1, 'oak', 'purpur', [
        '.HXXXXD.', '..HXXD..', '.hxxxxd.', '.hxhxxd.', '.hxxhxd.', '.hxxxxd.', '..HXXD..', '.HXXXXD.']),
    'great_blast': ('Great Blast', 'legendary', 3, 'flame', 'star', [
        'X..H..X.', '.H.HX.D.', '..HhxD..', 'HHhHHxDD', '..xxxD..', '.X.XD.D.', 'X..D..D.', '........']),
    'veinminer': ('Veinminer', 'legendary', 3, 'diamond', None, [
        'H.......', '.H...H..', '..X.H...', '...XX...', '...X.X..', '..X...XD', '.H....D.', 'H.....D.']),
    # ---- Woodcutting
    'leaf_fall': ('Leaf Fall', 'uncommon', 3, 'leaves_green', 'leaves_green', [
        '.....HX.', '...HXXXD', '..HXXXXD', '.HXXXDD.', '.XXXD...', '.XD.....', 'X..h.h..', '...h..h.']),
    'orchard': ('Orchard', 'uncommon', 3, 'apple', 'leaves_green', [
        '....dh..', '...d.hx.', '.HXdXX..', 'HXXXXXXD', 'HXHXXXXD', 'HXXXXXXD', '.XXXXXD.', '..XD.D..']),
    'canopy_stride': ('Canopy Stride', 'uncommon', None, 'leather', 'leaves_green', [
        '.hxd....', '..HXD...', '..HXD...', '..HXD...', '..HXXXD.', '..HXXXXD', '..XXXXXD', '..DDDDDD']),
    'replant': ('Replant', 'rare', 1, 'leaves_green', 'oak_log', [
        '.HX..HX.', 'HXXDHXXD', '.HXDXXD.', '...hx...', '...hx...', '..dhxd..', '.dddddd.', '........']),
    'tree_dash': ('Tree Dash', 'rare', 3, 'leaves_green', 'oak_log', [
        '....HXX.', '...HXXXD', '...HXXXD', 'H...XXD.', '.....hd.', 'HX...hd.', '.....hd.', '....dddd']),
    'treefeller': ('Treefeller', 'epic', 3, 'leaves_green', 'oak_log', [
        '....HXXD', '...HXXXD', '..HXXXXD', '..XXXXD.', '.hdDD...', '.hd.....', 'hd......', 'dd......']),
    'boomerang': ('Boomerang', 'epic', None, 'oak', None, [
        'HXXD....', 'HXXXD...', '.HXXD...', '..HXXD..', '..HXXD..', '.HXXD...', 'HXXD....', 'HXD.....']),
    'great_fell': ('Great Fell', 'legendary', 3, 'leaves_green', 'oak_log', [
        '.HX..HX.', 'HXXDHXXD', '.hd..hd.', '..HXXD..', '.HXXXXD.', '...hd...', '...hd...', '........']),
    # ---- Excavation
    'prospector': ('Prospector', 'uncommon', 3, 'iron', 'diamond', [
        '.HXXXD..', 'HX..XD..', 'X.hxXD..', 'X.xdXD..', 'HX..XD..', '.HXXXDXD', '......XD', '.......D']),
    'dig_dash': ('Dig Dash', 'rare', 3, 'iron', 'sand', [
        '.....HXX', '....HXXD', '...XXXD.', '..XD....', '.XD.hx..', 'XD.hxx..', '.hxx..hx', '...hxx..']),
    'tunnel': ('Tunnel', 'epic', 3, 'dirt', 'flame', [
        'HHHHHHHX', 'HXXXXXXD', 'HX....XD', 'HX.hx.XD', 'HX.xd.XD', 'HX....XD', 'XXXXXXXD', 'DDDDDDDD']),
    # Worm Form (#659): a pink worm curling out of dirt
    'worm_form': ('Worm Form', 'epic', 4, {'P': 'f5b0b0', 'p': 'd98080', 'q': 'a85a62', 'D': '8b5a3c',
                                           'd': '6b4329', 'e': '4a2e1c', '_shadow': '140a08'}, None, [
        '...pPp..', '..pPPPq.', '..Pq....', '...Pp...', '....qP..', '...pPq..', 'DdDPqdDd', 'deddedde']),
    'great_dig': ('Great Dig', 'legendary', 3, 'dirt', 'sand', [
        '..HXXD..', '.HXXXXD.', 'HXXX..XD', 'HXX.hxXD', 'HX.hxxXD', 'HXXhxdXD', '.XXXXXD.', '..XXXD..']),
    # ---- Farming (Replant above is shared)
    'sweep': ('Sweep', 'epic', 4, 'iron', 'wheat', [
        '.HXXXXD.', 'HX....XD', 'X......D', '........', '.h.h.h..', '.x.x.x..', '.x.x.x..', '.d.d.d..']),
    'bloom': ('Bloom', 'epic', 3, 'leaves_green', 'emerald', [
        '.x......', 'xhx..HX.', '.x.HXXD.', '..HXXD..', '....D..x', '....D.xh', '...DD..x', '........']),
    # Plow (#659, Design canvas 6E1ADY86Vh2drVrN1reBcr): a hoe over a grid of tilled squares
    'plow': ('Plow', 'uncommon', 4, {'I': 'e8e8e8', 'i': 'a8a8a8', 'k': '6b6b6b', 'W': '9c7045', 'F': '9a6a43',
                                     'f': '6e4a2c', 'd': '4a2e1a', '_shadow': '140d07'}, None, [
        '.kIIIIi.', '.Ii...W.', '......W.', '.....W..', 'FFfFFfFF', 'ffdffdff', 'FFfFFfFF', 'ffdffdff']),
    'harvest_wave': ('Harvest Wave', 'legendary', 3, 'wheat', 'diamond', [
        '..hxxd..', '.h....d.', 'h..HX..d', 'x.HXXD.d', 'x..XDxxd', 'x...D..d', '.d....d.', '..dddd..']),
    # ---- Combat & Archery (docs/jobs/combat-archery.md)
    'damage': ('Damage', 'common', None, 'iron', 'redstone', [
        '......HX', '.....HXD', '....HXD.', '.h.HXD..', '..hXD...', '..dhx...', '.d..dx..', 'd.......']),
    'attack_speed': ('Attack Speed', 'common', None, 'iron', 'breeze', [
        '......HX', 'hx...HXD', '....HXD.', 'hx.HXD..', '..DXD...', 'hxDD....', '..D.D...', '.D......']),
    'smite': ('Smite', 'common', None, {'G': '7fbf5a', 'g': '5a9a40', 'q': '35652a', 'k': '141a10', 'Y': 'ffe27a',
                                       '_shadow': '0c140a'}, None, [
        '...YY...', '.GGGGGG.', 'GGgGGgGG', 'GkkGGkkg', 'GGGqqGGg', 'gGqqqqGg', '.ggggggq', '........']),
    'bane_of_arthropods': ('Bane of Arthropods', 'common', None, {'k': '2a2422', 'K': '3a302c', 'r': 'ff2a2a',
                                                                  '_shadow': '0a0808'}, None, [
        'k......k', '.k.KK.k.', '..KKKK..', 'kKKrrKKk', '..KKKK..', '.kKKKKk.', 'k..KK..k', '........']),
    'blade_orbit': ('Blade Orbit', 'uncommon', 8, 'iron', 'breeze', [
        '..xxx.HX', '.x...HXD', 'x...HXD.', 'x..hh..x', 'x..hh..x', '.HX...x.', 'HXD..x..', 'XD.xx...']),
    'turret': ('Turret', 'rare', 5, 'oak', 'iron', [
        '..HXXD..', '.HX..XD.', 'HX.hx.XD', '...hx...', '...hx...', '..dhxd..', '.d.hx.d.', 'd..dd..d']),
    'multishot': ('Multishot', 'rare', None, {'H': 'ffffff', 'X': 'c1c1c1', 'D': '6b6b6b', 's': '896727',
                                              'f': 'f2f2f2', 'F': 'b8b8b8', '_shadow': '0c0c0c'}, None, [
        'HX.HX.HX', 'XD.XD.XD', 's..s..s.', 's..s..s.', 's..s..s.', 's..s..s.', 'fF.fF.fF', 'F..F..F.']),
    'laser': ('Laser', 'epic', 4, {'W': 'ffffff', 'P': 'ffb0ff', 'p': 'ff55ff', 'q': 'a030a0', '_shadow': '1a0420'}, None, [
        '.....p.p', '......W.', '.....pWp', '....pWP.', '...pWP..', '..pWP...', '.pWP....', 'pWP.....']),
    'arrow_rain': ('Arrow Rain', 'epic', 4, {'H': 'ffffff', 'X': 'c1c1c1', 's': '896727', 'f': 'f2f2f2',
                                             'p': 'ff55ff', '_shadow': '0c0c0c'}, None, [
        'f..f..f.', 's..s..s.', 's..s..s.', 's..s..s.', 'X..X..X.', 'H..H..H.', '........', 'p.p.p.p.']),
    'wither': ('Wither', 'legendary', 1, {'W': 'e6e2d2', 'w': '9c988c', 'k': '1a1414', 'p': '7a3a9a',
                                          '_shadow': '0a0606'}, None, [
        '.WWWWWW.', 'WWWWWWWw', 'WkkWWkkw', 'WkkWWkkw', 'WWWkkWWw', '.wWWWWw.', '.w.w.w..', '..p..p..']),
    # Fire Aspect: a sword blade with flames climbing along it (not Smelt's lone flame)
    'fire_aspect': ('Fire Aspect', 'uncommon', None, {'H': 'ffffff', 'X': 'c8d4dc', 'D': '7a8a96', 'g': 'f2d36b',
                                                      'n': '6e4a2c', 'Y': 'ffe27a', 'O': 'ff9a1f', 'R': 'e0401a',
                                                      '_shadow': '1a0804'}, None, [
        '.Y....HX', '.O...HXD', 'ROY.HXD.', '.RYHXD.Y', '.gHXD.YO', '..gDYYOR', '.n.gOOR.', 'n...RR..']),
    # Batch 2 (#824 follow-up): Infinity (vanilla enchant), Sword Arrow, Homing, Flying Sword
    # Infinity: the vanilla arrow under a gold infinity loop
    'infinity': ('Infinity', 'rare', 4, {'G': 'ffe27a', 'g': 'c9a23a', 'H': 'ffffff', 'X': 'c1c1c1', 's': '896727',
                                         'f': 'f2f2f2', '_shadow': '0c0c0c'}, None, [
        '.gG..Gg.', 'G..gG..g', 'g..Gg..G', '.Gg..gG.', '........', 'f.....X.', '.fsssssH', 'f.....X.']),
    # Sword Arrow: a sword flying like an arrow, fletching on the pommel, speed lines behind
    'sword_arrow': ('Sword Arrow', 'legendary', 1, {'H': 'ffffff', 'X': 'c8d4dc', 'D': '7a8a96', 'g': 'f2d36b',
                                                    'n': '6e4a2c', 'f': 'f2f2f2', 'F': 'b8b8b8', 'w': '8fe6ff',
                                                    '_shadow': '0a0c10'}, None, [
        '......HX', '.....HXD', 'w...HXD.', '...HXD..', 'w.gXD...', '..ng....', '.fn.....', 'fF......']),
    # Homing: an arrow on a curved path into a red target mark
    'homing': ('Homing', 'legendary', 1, {'H': 'ffffff', 'X': 'c1c1c1', 's': '896727', 'f': 'f2f2f2', 'F': 'b8b8b8',
                                          'p': 'ff8ad8', 'R': 'ff4040', 'r': 'b81c1c', '_shadow': '0c0c0c'}, None, [
        'fFssXH..', 'f...X.p.', '.......p', '.......p', '......p.', '..rRrp..', '..R.R...', '..rRr...']),
    # Flying Sword: a figure standing on a big flat sword
    'flying_sword': ('Flying Sword', 'legendary', 5, {'K': 'f0c090', 'k': 'b8845a', 'B': '5a8ad8', 'b': '2a4a8a',
                                                      'H': 'ffffff', 'X': 'c8d4dc', 'D': '7a8a96', 'g': 'f2d36b',
                                                      'n': '6e4a2c', 'w': '8fe6ff', '_shadow': '0a0c10'}, None, [
        '....Kk..', '....kk..', '...BBb..', '...BBb..', '....bb..', '....b.b.', 'ngHHHHHX', '.gXXXXDD']),
    # ---- General Player Runes (docs/player-runes.md); Swiftness and Double Jump move to Agility later
    'vitality': ('Vitality', 'rare', 5, 'apple', None, [
        '.HX..HX.', 'HHXXHXXD', 'HXXXXXXD', 'HXXXXXXD', '.XXXXXD.', '..XXXD..', '...XD...', '........']),
    'aegis': ('Aegis', 'rare', 7, 'absorb', None, [  # yellow absorption heart (Vitality's heart, in gold)
        '.HX..HX.', 'HHXXHXXD', 'HXXXXXXD', 'HXXXXXXD', '.XXXXXD.', '..XXXD..', '...XD...', '........']),
    'protection': ('<type> Protection', 'uncommon', 3, 'iron', None, [
        'HHHXXXXD', 'HSSSSSSD', 'HSSSSSSD', 'HSSSSSSD', '.HSSSSD.', '.HXSSXD.', '..HXXD..', '...XD...']),
    'swiftness': ('Swiftness', 'uncommon', 5, 'diamond', None, [
        '........', 'HX..HX..', '.HX..HX.', '..XD..XD', '..XD..XD', '.XD..XD.', 'XD..XD..', '........']),
    'double_jump': ('Double Jump', 'epic', None, 'feather', 'breeze', [
        '...HX...', '..HXXD..', '.HX..XD.', '...HX...', '..HXXD..', '.HX..XD.', '........', '.hxxxxd.']),
    # ---- Agility (docs/jobs/agility.md), Design canvas https://claude.ai/artifact/QhKXDt87RGyP7E6eWPsayC
    # Dash: a player running, speed lines behind
    'dash': ('Dash', 'common', None, {'K': 'f0c090', 'B': '5a8ad8', 'b': '2a4a8a', 'w': '8fe6ff', 'W': 'e8fbff', '_shadow': '0a0c10'}, None, [
        '.....KK.', 'WWw..KK.', '...BBB..', '.WwbBBBK',
        '...BBb..', 'WWw.bb..', '..bb..b.', '.b....b.']),
    # Auto-step: an arrow going up grass steps
    'auto_step': ('Auto-step', 'uncommon', 3, {'T': '7fd048', 'D': '9a6a43', 'd': '6e4a2c', 'W': 'ffffff', '_shadow': '0a0d06'}, None, [
        '..WWWW..', '....WW..', '...W.WTT', '..W...dD',
        '.W..TTDd', '....dDdD', '..TTDdDd', 'TTdDdDdD']),
    # Charged Jump: a charge bar, a player going up
    'charged_jump': ('Charged Jump', 'rare', None, {'K': 'f0c090', 'B': '6a9af0', 'b': '3f66b8', 'k': 'd8d8d8', 'R': 'ff5a3a', 'O': 'ffb040', 'Y': 'ffe27a', 'G': '8fe34a', '_shadow': '0c0c0c'}, None, [
        'kkk..GG.', 'kRk.GGGG', 'kOk.G..G', 'kYk.....',
        'kYk..KK.', 'kGk.BBBB', 'kGk..BB.', 'kkk.b..b']),
    # Ice Skater: a red ice skate on ice
    'ice_skater': ('Ice Skater', 'uncommon', None, {'R': 'e05050', 'r': 'a82c2c', 'W': 'ffffff', 'I': 'e8f4ff', 'i': '9fc4dc', 'C': '7fdcff', '_shadow': '0a0c10'}, None, [
        '.WWWW...', '.RWRr...', '.RRWr...', '.RWRRRr.',
        '.RRRRRRr', '..i..i..', 'IIIIIIIi', 'CC.CCC.C']),
    # Moon Jump: a player floating in a crescent moon
    'moon_jump': ('Moon Jump', 'rare', 9, {'K': 'f0c090', 'B': '6a9af0', 'b': '3f66b8', 'M': 'fff3b0', 'm': 'e0c060', '_shadow': '0a0c14'}, None, [
        '..MMM...', '.MMm....', 'MMm..KK.', 'MM..BBBB',
        'MM...BB.', 'MMm.b..b', '.MMm...M', '..MMMMM.']),
    # Ground Slam: a big arrow cracking the ground
    'ground_slam': ('Ground Slam', 'rare', None, {'O': 'ffc050', 'o': 'f08020', 'f': 'ff5a20', 'S': 'b8b8b8', 's': '7a7a7a', 'k': '1a1a1a', '_shadow': '0c0806'}, None, [
        '...Oo...', '...Oo...', '.OOOooo.', '..OOoo..',
        'f..Oo..f', '.f....f.', 'SSSkkSSS', 'sSkSSkSs']),
    # Wall Climb: a player on a brick wall, arrows up
    'wall_climb': ('Wall Climb', 'epic', None, {'K': 'f0c090', 'B': '6a9af0', 'b': '3f66b8', 'G': '8fe34a', 'R': 'c86a54', 'm': 'e0d0c0', '_shadow': '0c0806'}, None, [
        '.G...mRR', 'GGG..RRm', '...KKmRR', '.G.KKBRm',
        'GGGBBmRR', '...BBBRm', '...b.mRR', '..bb.RRm']),
    # Take-off: a winged player, flames under the feet
    'take_off': ('Take-off', 'common', None, {'K': 'f0c090', 'B': '5a8ad8', 'b': '2a4a8a', 'W': 'ffffff', 'w': 'c4c8dc', 'Y': 'fff3a0', 'O': 'ffb040', 'o': 'ff6a20', '_shadow': '0a0c10'}, None, [
        'W..KK..W', 'WW.KK.WW', 'wWWBBWWw', '.wWBBWw.',
        '..wbbw..', '...YY...', '..OYYO..', '.o.OO.o.']),
    # Dive Bomb: the same player, head down into an explosion
    'dive_bomb': ('Dive Bomb', 'epic', None, {'K': 'f0c090', 'B': '6a9af0', 'b': '3f66b8', 'W': 'ffffff', 'w': 'c4c8dc', 'O': 'ffb040', 'o': 'ff5a20', 'Y': 'fff3a0', '_shadow': '100604'}, None, [
        'W..bb..W', 'WW.bb.WW', 'wWWBBWWw', '.wWBBWw.',
        '...KK...', 'o......o', '.oOYYOo.', 'oOYYYYOo']),
    # Elytra: the elytra wings
    'elytra': ('Elytra', 'legendary', 1, {'P': 'e8e4f4', 'p': 'b4aecc', 'q': '7a7494', 'k': '5a5472', '_shadow': '0a0810'}, None, [
        '..pkkp..', '.PpqqpP.', 'PPPkkPPP', 'PPPqqPPP',
        'PPp..pPP', 'PPp..pPP', 'Pp....pP', 'q......q']),
    # Ender Pocket (#659): an ender chest with a green "+"
    'ender_pocket': ('Ender Pocket', 'rare', 3, {'O': '5f8c84', 'o': '365a58', 'x': '203a3a', 'E': '7ff5c8',
                                                 'e': '2fb08a', '_shadow': '05100f'}, None, [
        '......e.', '.....eEe', 'OOOOO.e.', 'OoooOO..', 'OoEeooO.', 'OOOOOOO.', 'OoooooO.', 'OxxxxxO.']),
    # Armor Runes (D18): a spiky thorn burst
    'thorns': ('Thorns', 'rare', 3, 'leaves_green', 'iron', [
        'D..HX..D', '.D.HX.D.', '..DHXD..', 'HHHXXXXD', 'DDDXXXHH', '..DXHD..', '.D.XD.D.', 'D..XD..D']),
    # Frost Walker (D18): an ice snowflake
    'frost_walker': ('Frost Walker', 'epic', 2, 'diamond', 'iron', [
        '...HX...', '.D.HX.D.', '..DHXD..', 'HHHXXXXD', 'DDDXXXHH', '..DXHD..', '.D.XD.D.', '...XD...']),
    # Respiration (D18): air bubbles
    'respiration': ('Respiration', 'uncommon', 3, 'diamond', 'iron', [
        '...HX...', '..HXXD..', '..XDDX..', '...DD...', '.HX..HX.', 'HXXD.XXD', 'HXXD.XXD', '.DD...DD']),
    # Aqua Affinity (D18): a water drop
    'aqua_affinity': ('Aqua Affinity', 'uncommon', 1, 'diamond', 'iron', [
        '...HX...', '...HX...', '..HXXD..', '..HXXD..', '.HXXXXD.', 'HXXXXXXD', '.XXXXXD.', '..DDDD..']),
    # Soul Speed (D18): a soul flame
    'soul_speed': ('Soul Speed', 'uncommon', 3, 'diamond', 'iron', [
        '...HX...', '..HXX...', '..HXXD..', '.HXXXXD.', '.HXXXXD.', '.HXXXXD.', '..DXXD..', '...DD...']),
    # Depth Strider (D18): waves
    'depth_strider': ('Depth Strider', 'rare', 3, 'lapis', 'diamond', [
        '........', '.HX..HX.', 'HX.DHX.D', 'D..HX..D', '.HX..HX.', 'HX.DHX.D', 'D..HX..D', '........']),
    # Swift Sneak (D18): a crouching boot print
    'swift_sneak': ('Swift Sneak', 'rare', 3, 'iron', 'diamond', [
        '........', '.HXXD...', '.HXXXD..', '.HXXXXD.', '.DXXXXXD', '..DDDDDD', '........', '........']),
    # Light Step (D27, #644): a feather over tilled farmland
    'light_step': ('Light Step', 'epic', 1, {'W': 'ffffff', 'w': 'd8d8d8', 'g': 'a0a0a0', 'F': '9a6a43',
                                             'f': '6e4a2c', 'd': '4a2e1a', '_shadow': '120b06'}, None, [
        '......WW', '....wWWW', '...wWgW.', '..wWgw..', '..Wgw...', '.g......', 'FfFfFfFf', 'dfdfdfdf']),
    # Zap (D27, #644): a forked electric arc from a copper armor stud
    'zap': ('Zap', 'rare', 3, {'W': 'ffffff', 'L': 'a8e4ff', 'B': '4fb3ff', 'c': 'f0956a', 'C': 'c4603a',
                              'D': '8a3d22', '_shadow': '101a24'}, None, [
        '.W....W.', '..L..L..', '...BL...', '..WB....', '...LW...', '..BL....', '.cCB....', 'cCCD....']),
    # Life Sight (#659): an eye over a red health bar
    'life_sight': ('Life Sight', 'uncommon', 4, {'W': 'ffffff', 'w': 'c8c8c8', 'R': 'ff4040', 'r': 'b81c1c',
                                                 'k': '3a0a0a', '_shadow': '140404'}, None, [
        '..wwww..', '.wWrrWw.', 'wWrkkrWw', '.wWrrWw.', '..wwww..', '........', 'RRRRRRrk', 'rrrrrrkk']),
    # Repair Runes (design ticket #700): own colours in CUSTOM_LOGOS (a grey anvil + green sparkle; a cyan ring + gold hourglass)
    'mending': ('Mending', 'rare', 1, 'iron', None, [
        '...hG...', '..hGGq..', '..GGqq..', '...qq...', 'IIIIIIIi', '.kIIIik.', '...Ii...', '.IIIIIi.']),
    'renewal': ('Renewal', 'rare', 1, 'iron', None, [
        '..cCCc..', '.C....C.', 'C.ssss.C', 'C..sS..d', 'c..Ss...', 'C.ssss.d', '.C...dCd', '..Cdd...']),
    # Size Runes (#457): the same full-size grey player, a big arrow up (green) or down (red)
    'growth': ('Growth', 'common', 150, 'leaves_green', 'iron', [
        '.hx..HX.', '.xd.HXXD', 'hxxdHXXD', 'hxxd.XD.', 'hxxd.XD.', '.xd..XD.', '.xd..XD.', '........']),
    'shrink': ('Shrink', 'common', 9, 'apple', 'iron', [
        '.hx..XD.', '.xd..XD.', 'hxxd.XD.', 'hxxd.XD.', 'hxxdHXXD', '.xd.HXXD', '.xd..XD.', '........']),
}

# -- Fishing Runes (docs/art-direction.md, "Fishing Runes") ------------------------
# Lure and Luck of the Sea are vanilla enchantments: logos generated here. The 4 others are pixel for pixel the
# validated canvas (issue #943). A blue fish (the last 4 rows) = Fishing Spots, in Frequent Spots and Chum.
_SPOT = {'A': '9fe3ff', 'B': '45a8ee', 'b': '1d5fb8', 'k': '081428', '_shadow': '081428'}
_FISH = ['.AAAA..A', 'AkBBBBAB', 'BBBBBBBb', '.bbbb..b']
FISHING_RUNES = {
    # Lure: a red and white fishing float on its line, ripples around = the fish come faster
    'lure': ('Lure', 'common', 5, {'s': 'e8e8e8', 'R': 'ff5a5a', 'r': 'c22a2a', 'W': 'ffffff', 'w': 'c8c8c8',
                                   'A': '9fe3ff', 'B': '45a8ee', '_shadow': '0a1420'}, None, [
        '...s....', '...s....', '..RRRr..', '.RRRRrr.', '.WWWWww.', 'B.WWww.B', '.A....A.', '..ABBA..']),
    # Frequent Spots: a green "+" over a Fishing Spot = more spots
    'frequent_spots': ('Frequent Spots', 'uncommon', 5, dict(_SPOT, E='8af56e', e='2fae3a'), None, [
        '.....E..', '.A..EEe.', 'A....e..', '........'] + _FISH),
    # Lasting Spots: an hourglass full of water = the spots stay longer
    'lasting_spots': ('Lasting Spots', 'uncommon', 5, dict(_SPOT, W='ffffff', n='c08a52', N='8f5e32'), None, [
        'nnnnnnnN', '.W.AA.W.', '..WBBW..', '...WB...', '..W.BW..', '.W.AB.W.', '.WABBbW.', 'nnnnnnnN']),
    # Luck of the Sea: a gold glint over two waves = better Rarity odds
    'luck_of_the_sea': ('Luck of the Sea', 'rare', 5, dict(_SPOT, G='ffd35a', g='c9921a', W='fffbd0'), None, [
        '...G....', '...G....', '.GGWgg..', '...g....', '...g....', '.AA..AA.', 'ABBAABBA', 'bbbbbbbb']),
    # Lava Fishing: a fishing rod with its line in lava
    'lava_fishing': ('Lava Fishing', 'epic', 1, {'w': 'c08a52', 'd': '8a5a2c', 's': 'e8e8e8', 'H': 'ffffff', 'Y': 'ffd35a',
                                                 'O': 'f48522', 'R': 'ca4e06', '_shadow': '1a0804'}, None, [
        '....ww..', '...wdds.', '..wd..s.', '.wd...s.', 'wd..H.H.', 'd...HHH.', 'YOYOOYOY', 'RORROORR']),
    # Chum: bait falling, the fish comes = it makes a Fishing Spot
    'chum': ('Chum', 'epic', 4, dict(_SPOT, P='ffc2ba', p='e0706a', q='a83a44'), None, [
        '....Pp..', '.Pp.pq..', '.pq.....', '........'] + _FISH),
}
RUNES.update(FISHING_RUNES)
FISHING = list(FISHING_RUNES)

# -- Allay Runes (docs/art-direction.md, "Allay Runes") ---------------------------
# Validated Claude Design canvas: https://claude.ai/artifact/MQRUQjqCHUrt6NUnpuQdjD (issue #676).
# Own stone per Rarity (`allay_<rarity>` = base + wings + crystal) and 9 logos with their own colours.
AL = {'a': 'c2f3ff', 'A': '5fd0f2', 'Z': '2b8ec7'}
_ALC = dict(Y='fff3a0', y='f2c94c', n='c08a52', N='8f5e32', M='5e3a1c', I='e8e8e8', i='a8a8a8', k='6b6b6b',
            G='7ccf4a', g='4a9a2a', q='2f6a1a', D='9a6a43', d='6e4a2c', e='4a2e1a', W='f2d36b', w='c9a23a',
            v='8a6a1f', O='ffd75e', o='c99a2e', R='ff5a5a', r='c22a2a', B='e8f4ff', b='8fb0c8')
_ALKEY = {**AL, **_ALC, '_shadow': '0a1420'}
# id: (name, rarity, max rank, grid): Rarity and Ranks match the Rune modules
ALLAY_RUNES = {
    'allay_collector': ('Allay Collector', 'epic', 5, ["a.....a.", ".A...A..", "..a.a...", "...nn...", "..NnnN..", ".NnnnnN.", ".NnnnnN.", "..MMMM.."]),
    'allay_guardian': ('Allay Guardian', 'epic', 5, [".aA.....", "aAAa..Y.", ".AZ..Yy.", "..Z.Yy..", "...YYYy.", "....yY..", "...yY...", "...y...."]),
    'allay_prospector': ('Allay Prospector', 'rare', 3, ["..aA....", ".aAAa...", "..AZ....", "AaAaAaA.", "a.....a.", "A.Oo..A.", "a..oO.a.", "AaAaAaA."]),
    'allay_miner': ('Allay Miner', 'rare', 5, [".aA.....", "aAAa....", ".AZ.III.", "..ZI.kIi", "....k..I", "...k....", "..k.....", ".k......"]),
    'allay_leaf_clearer': ('Allay Leaf Clearer', 'rare', 4, ["........", "GG..a.G.", "Gga..aGg", "qgG.a..q", "qg.a..G.", "q....Gg.", "q.......", "q......."]),
    'allay_forester': ('Allay Forester', 'rare', 4, [".aA.....", "aAAa.Gg.", ".AZaGGgG", "..Z..qg.", ".....q..", "....Gq..", ".....q..", "...gqqg."]),
    'allay_digger': ('Allay Digger', 'rare', 5, [".....aA.", "....aAAZ", "....AAZ.", "...Z....", "..Z.....", ".Z..Dd..", "aZ.DDdd.", "...dee.."]),
    'allay_harvester': ('Allay Harvester', 'rare', 5, ["..aAAa..", ".a....A.", "a.W.W..Z", ".WwWwW..", "..w.w.w.", "..v.v.v.", "..v.v.v.", "........"]),
    'allay_gardener': ('Allay Gardener', 'rare', 5, [".a....a.", "aAa..aAa", ".a....a.", "...G....", "..GgGg..", "...qg...", "...q....", "..qqqq.."]),
    # Combat & Archery (docs/jobs/combat-archery.md)
    'allay_squire': ('Allay Squire', 'epic', 1, [".aA.....", "aAAa..II", ".AZ..IIi", "..Z.IIi.", "...IIi..", "..nIi...", "..Nn....", ".N.n...."]),
    'allay_marksman': ('Allay Marksman', 'epic', 1, [".aA.....", "aAAa....", ".AZ.nnnN", "..Zn...I", "...n..I.", "...n.I..", "...nI...", "....N..."]),
    'allay_medic': ('Allay Medic', 'epic', 4, [".aA.....", "aAAa..B.", ".AZ..bBb", "..Z...b.", "....bRRb", "...bRRRr", "...bRrrr", "....brr."]),
}
for _id, (_n, _r, _m, _g) in ALLAY_RUNES.items():
    RUNES[_id] = (_n, _r, _m, _ALKEY, None, _g)

# Allay tell: wings on both sides of the tablet, bigger with Rarity; the Rare gem becomes an Allay crystal
_WING = {1: [(1, 6, 'a'), (1, 7, 'A')],
         2: [(1, 5, 'a'), (1, 6, 'A'), (0, 6, 'a'), (1, 7, 'A'), (0, 7, 'Z')],
         3: [(1, 4, 'a'), (1, 5, 'a'), (0, 5, 'a'), (1, 6, 'A'), (0, 6, 'A'), (1, 7, 'A'), (0, 7, 'Z'), (1, 8, 'Z')]}
_WING_SIZE = {'common': 1, 'uncommon': 2, 'rare': 2, 'epic': 3, 'legendary': 3}


def tell(p, rarity):
    for x, y, c in _WING[_WING_SIZE[rarity]]:
        col = hx('f2d36b') if (rarity == 'legendary' and c == 'a') else hx(AL[c])  # gold-tipped Legendary wings
        p.set(x, y, col)
        p.set(15 - x, y, col)
    if rarity == 'rare':
        p.set(7, 1, hx(AL['a'])); p.set(8, 1, hx(AL['A'])); p.set(7, 2, hx(AL['A'])); p.set(8, 2, hx(AL['Z']))
    if rarity in ('common', 'uncommon'):  # small cyan inlay at top centre
        p.set(7, 2, hx(AL['A'])); p.set(8, 2, hx(AL['Z']))
    return p


def allay_base(rarity):
    return tell(base(rarity), rarity)


def allay_frames():
    return [tell(f, 'legendary') for f in legendary_frames()]


# -- Cursed (cursed.py): its own tier, never in RARITIES -------------------------
RUNES.update(cursed.RUNES)
_WING_SIZE['cursed'] = 3


def cursed_frames(allay=False):
    return [tell(f, 'cursed') if allay else f for f in cursed.frames()]


def is_allay(rid):
    return rid.startswith('allay_')


def base_name(rid, rarity):
    """Layer-0 texture name: `allay_<rarity>` for Allay Runes (RuneLook.ALLAY), else `<rarity>`."""
    return ('allay_' if is_allay(rid) else '') + rarity


MINING = ['efficiency', 'unbreaking', 'fortune', 'magnet', 'ore_sense', 'deepstride', 'smelt',
          'cache_hunter', 'ore_dash', 'blast_mine', 'ore_bloom', 'silk_touch', 'great_blast', 'veinminer']
GENERAL = ['recharge']  # Tool Runes with no Job
WOODCUTTING = ['leaf_fall', 'orchard', 'canopy_stride', 'replant', 'tree_dash',
               'treefeller', 'boomerang', 'great_fell']
EXCAVATION = ['prospector', 'dig_dash', 'tunnel', 'great_dig', 'worm_form']
FARMING = ['replant', 'sweep', 'bloom', 'plow', 'harvest_wave']
PLAYER = ['vitality', 'aegis', 'protection', 'swiftness', 'double_jump', 'growth', 'shrink', 'ender_pocket', 'life_sight']
AGILITY = ['dash', 'auto_step', 'charged_jump', 'ice_skater', 'moon_jump', 'ground_slam',
           'wall_climb', 'take_off', 'dive_bomb', 'elytra']
COMBAT = ['damage', 'attack_speed', 'smite', 'bane_of_arthropods', 'blade_orbit', 'turret', 'multishot', 'laser',
          'arrow_rain', 'wither', 'boomerang', 'allay_squire', 'allay_marksman', 'allay_medic',
          'fire_aspect']
ARMOR = ['thorns', 'frost_walker', 'light_step', 'zap', 'respiration', 'aqua_affinity', 'soul_speed', 'depth_strider', 'swift_sneak']


def _ramp_key(prim, sec):
    p = R(prim)
    k = {'H': p[3], 'X': p[2], 'D': p[1], 'S': darken(p[0], 0.6)}
    s = R(sec) if sec else p
    k.update({'h': s[3], 'x': s[2], 'd': s[1]})
    return k


# Logos with their own palette (key, shadow colour) instead of a material ramp: exact colours of the validated canvas.
CUSTOM_LOGOS = {
    'mending': ({'h': 'e8ffc8', 'G': '8fe34a', 'q': '3f8a1a', 'I': 'd8d8d8', 'i': '9a9a9a', 'k': '5a5a5a'}, '0c1a06'),
    'renewal': ({'c': 'c2f7ff', 'C': '5fd8e8', 'd': '2a8a9a', 's': 'f2d36b', 'S': 'c9a23a'}, '06161a'),
}


def logo(rid):
    _, _, _, prim, sec, grid = RUNES[rid]
    if rid in CUSTOM_LOGOS:
        key, shade = CUSTOM_LOGOS[rid]
        key = {c: hx(v) for c, v in key.items()}
        shadow = hx(shade)
    elif isinstance(prim, dict):  # hand-picked colours from a validated Design canvas: {char: 'rrggbb', '_shadow': ...}
        key = {k: hx(v) for k, v in prim.items() if k != '_shadow'}
        shadow = hx(prim['_shadow'])
    else:
        key = _ramp_key(prim, sec)
        shadow = darken(R(prim)[0], 0.35)
    p = Pix()
    filled = {(LX + x, LY + y) for y, r in enumerate(grid) for x, ch in enumerate(r) if ch != '.'}
    for x, y in filled:
        if (x + 1, y + 1) not in filled:
            p.set(x + 1, y + 1, shadow)
    p.grid(grid, key, LX, LY)
    return p


def socket_cells(rid):
    return [(LX + x, LY + y) for y, r in enumerate(RUNES[rid][5]) for x, ch in enumerate(r) if ch == 'S']


# -- layer 2: sockets (variants) ------------------------------------------------
VARIANTS = {
    # variant key = the Rune id (vanilla names, rework D17)
    'protection': {'fire_protection': 'flame', 'blast_protection': 'redstone', 'projectile_protection': 'flint',
                   'feather_falling': 'breeze',
                   'protection': None},  # None = no socket colour (all damage, rework D18)
}


# a variant whose Rarity differs from its family's (stone = Rarity): Feather Falling is Rare (D18)
VARIANT_RARITY = {'feather_falling': 'rare', 'protection': 'common'}


# a variant whose Max Rank differs from its family's
VARIANT_MAX_RANK = {'feather_falling': 5}


def variant_max_rank(rid, variant=None):
    return VARIANT_MAX_RANK.get(variant, RUNES[rid][2])


def variant_rarity(rid, variant=None):
    return VARIANT_RARITY.get(variant, RUNES[rid][1])


def socket(rid, mat):
    cells = socket_cells(rid)
    xs = [c[0] for c in cells]; ys = [c[1] for c in cells]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    d, m, l, h = R(mat)
    p = Pix()
    for x, y in cells:
        s = (x - x0) / max(1, x1 - x0) + (y - y0) / max(1, y1 - y0)  # 0 top-left .. 2 bottom-right
        p.set(x, y, h if s < 0.4 else l if s < 1.0 else m if s < 1.6 else d)
    return p


# -- layer 3: Roman numerals ----------------------------------------------------
FONT = {'I': ['X', 'X', 'X'], 'V': ['X.X', 'X.X', '.X.'], 'X': ['X.X', '.X.', 'X.X']}
MAX_NUMERAL = 20  # XVIII is the widest that fits (13 px + outline); Ranks above XX show XX


def roman(n):
    out = ''
    for v, s in [(10, 'X'), (9, 'IX'), (5, 'V'), (4, 'IV'), (1, 'I')]:
        while n >= v:
            out += s; n -= v
    return out


def numeral(n, maxed=False):
    s = roman(min(n, MAX_NUMERAL))
    w = sum(len(FONT[c][0]) for c in s) + len(s) - 1
    x0, y0 = (16 - w) // 2, 12
    fill = R('gold')[3] if maxed else hx('f2f2f2')
    edge = darken(R('gold')[0], 0.35) if maxed else hx('1c1c1c')
    pts = set()
    x = x0
    for c in s:
        g = FONT[c]
        for gy, row in enumerate(g):
            for gx, ch in enumerate(row):
                if ch == 'X':
                    pts.add((x + gx, y0 + gy))
        x += len(g[0]) + 1
    p = Pix()
    for px, py in pts:
        for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1), (1, 1)]:
            if (px + dx, py + dy) not in pts:
                p.set(px + dx, py + dy, edge)
    p.put(pts, fill)
    return p


# -- composition ----------------------------------------------------------------
def compose(rid, rank=None, variant=None):
    name, rarity, max_rank = RUNES[rid][:3]
    rarity = variant_rarity(rid, variant)
    if rarity == 'cursed':
        p = cursed_frames(is_allay(rid))[0]
    elif is_allay(rid):
        p = allay_frames()[0] if rarity == 'legendary' else allay_base(rarity)
    else:
        p = animated_base(rarity).copy()
    p.blit(logo(rid))
    if variant and VARIANTS[rid][variant]:
        p.blit(socket(rid, VARIANTS[rid][variant]))
    if rank and max_rank != 1:
        p.blit(numeral(rank, maxed=(rank == max_rank)))
    return p


def export(out=None):
    out = out or os.path.join(OUT, 'runes')
    for r in RARITIES:
        if r == 'legendary':
            fr = legendary_frames()
            strip = Pix(16, 16 * len(fr))
            for i, f in enumerate(fr):
                strip.blit(f, 0, 16 * i)
            strip.save(f'{out}/base/{r}.png')
            with open(f'{out}/base/{r}.png.mcmeta', 'w') as fh:
                fh.write('{"animation": {"frametime": %d}}\n' % FRAMETIME)
        else:
            base(r).save(f'{out}/base/{r}.png')
        if r == 'legendary':
            fr = allay_frames()
            strip = Pix(16, 16 * len(fr))
            for i, f in enumerate(fr):
                strip.blit(f, 0, 16 * i)
            strip.save(f'{out}/base/allay_{r}.png')
            with open(f'{out}/base/allay_{r}.png.mcmeta', 'w') as fh:
                fh.write('{"animation": {"frametime": %d}}\n' % FRAMETIME)
        else:
            allay_base(r).save(f'{out}/base/allay_{r}.png')
    for rid in RUNES:
        logo(rid).save(f'{out}/logo/{rid}.png')
    for rid, vs in VARIANTS.items():
        for v, mat in vs.items():
            if mat:
                socket(rid, mat).save(f'{out}/socket/{v}.png')
    for n in range(1, MAX_NUMERAL + 1):
        numeral(n).save(f'{out}/rank/{n}.png')
        numeral(n, True).save(f'{out}/rank/{n}_max.png')
    return out


if __name__ == '__main__':
    print(export())

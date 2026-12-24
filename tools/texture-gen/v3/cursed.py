"""Cursed Runes (docs/cursed-runes.md): the Cursed stone, its animation, and the 17 logos of ticket #1087.

Cursed is its own tier, outside the five Rarities. Black cracked stone, dark red light moving in the cracks.
Only `pix` is imported here, so `runes.py` can import this file. Logos: 8x8, one object, hand-picked colours.
"""
import math
from pix import Pix, hx

FRAMES, FRAMETIME = 12, 3
OUTLINE, BODY, SPECK = '070506', '1d181b', '262024'
EDGE_LIGHT, EDGE_DARK, EDGE_TOP = '3b3338', '0f0c0e', '51474d'
# light in the cracks, from cold to hot
GLOW = ['2e0709', '5a0c10', '8f1419', 'cf2426', 'ff6242']


def tablet():
    """Same tablet as the other stones: outline x2..13 / y1..14, bevel, rounded corners."""
    p = Pix()
    for y in range(1, 15):
        for x in range(2, 14):
            if (x, y) in [(2, 1), (13, 1), (2, 14), (13, 14)]:
                continue
            if x in (2, 13) or y in (1, 14):
                c = OUTLINE
            elif y == 2 or x == 3:
                c = EDGE_TOP if (x, y) == (3, 2) else EDGE_LIGHT
            elif y == 13 or x == 12:
                c = EDGE_DARK
            else:
                c = BODY
            p.set(x, y, c)
    return p.put([(4, 12), (11, 11), (10, 3)], SPECK)


# -- "Veins": four jagged cracks cut the rim, a light runs along each one (Alfred's pick of 3 versions) ---------
CRACKS = [
    [(5, 1), (5, 2), (4, 2), (4, 3), (3, 4), (2, 4)],
    [(13, 3), (12, 4), (12, 5), (13, 6), (12, 7)],
    [(2, 8), (3, 9), (3, 10), (2, 11), (3, 12)],
    [(13, 10), (12, 11), (12, 12), (11, 13), (10, 13), (10, 14)],
]


def stone(f):
    p = tablet()
    for k, path in enumerate(CRACKS):
        head = (f / FRAMES * (len(path) + 5) + k * 3) % (len(path) + 5)
        for i, xy in enumerate(path):
            d = head - i
            p.set(*xy, GLOW[4 if 0 <= d < 1 else 3 if -1 <= d < 2 else 2 if 0 <= d < 4 else 1])
    return p


def frames():
    return [stone(f) for f in range(FRAMES)]


# -- logos ----------------------------------------------------------------------
# id: (name, rarity, max rank, colours, None, grid), same shape as runes.RUNES
_S = '050304'
RUNES = {
    'glass': ('Glass', 'cursed', 3, {'W': 'ffffff', 'A': 'bfeaff', 'a': '6fb4d8', 'B': '4a86ac', 'k': '101c26', '_shadow': _S}, None, [
        '.WW..AA.', 'WAakaaaB', 'WaaakaaB', 'AaakaaaB', '.AaakaB.', '..AkaB..', '...AB...', '........']),
    'rooted': ('Rooted', 'cursed', 3, {'H': 'f0f0f0', 'I': 'c4c4c4', 'i': '8a8a8a', 'g': '7fcf4a', 'G': '4a9a2a', '_shadow': _S}, None, [
        '.HIIi...', '.HIIi...', '.HIIIIi.', '.HIIIIIi', '.iiiiiii', '.gGgGgGg', '.g..g..g', 'g..g...g']),
    'blood_price': ('Blood Price', 'cursed', 1, {'W': 'ffd0c8', 'H': 'ff6a5a', 'R': 'e8202a', 'r': '9c1018', '_shadow': _S}, None, [
        '...H....', '...HR...', '...RR...', '..HRRr..', '.HRRRRr.', '.WHRRRr.', '.HWRRRr.', '..Rrrr..']),
    'vampire': ('Vampire', 'cursed', 4, {'W': 'ffffff', 'w': 'c8c0b8', 'R': 'f02a32', 'r': '9c1018', 'k': '12060a', '_shadow': _S}, None, [
        'RRRRRRRR', 'RWWRRWWr', 'kWWkkWWk', '.WW..WW.', '.Ww..Ww.', '.W....W.', '.R....R.', '........']),
    'greed': ('Greed', 'cursed', 3, {'H': 'fff2a8', 'Y': 'ffd23a', 'y': 'd8941a', 'o': '8a5208', '_shadow': _S}, None, [
        'HHHH....', 'yyyo....', 'HHHH....', 'yyyo.HHH', 'HHHH.yyo', 'yyyo.HHH', 'HHHH.yyo', 'yyyo....']),
    'allay_feral': ('Feral Allay', 'cursed', 3, {'a': 'c2f3ff', 'A': '5fd0f2', 'Z': '2b8ec7', 'R': 'ff2a2a', 'k': '0a1420', 'W': 'ffffff', '_shadow': _S}, None, [
        '.aaAAAA.', 'aAAAAAAZ', 'akAAAAkZ', 'aRkAAkRZ', 'ARRAARRZ', 'AAAAAAAZ', 'AkWkWkkZ', '.ZZZZZZ.']),
    'shotgun': ('Shotgun', 'cursed', 3, {'W': 'ffffff', 'P': 'ff8aff', 'p': 'd040d0', '_shadow': _S}, None, [
        '.P....PP', '.P...PP.', '.P..PP..', '...PP...', 'WW......', 'WWW.PPPP', '.WW.....', '........']),
    'barrage': ('Barrage', 'cursed', 3, {'f': 'ffffff', 's': 'b98a3a', 'O': 'ffb040', 'R': 'ff4a2a', '_shadow': _S}, None, [
        '..RR.RRR', '..sR..OR', '.s...s.R', 'f...s...', '...s..RR', '..s...sR', 'fs...s..', 'ff..f...']),
    'heavy_hand': ('Heavy Hand', 'cursed', 3, {'H': 'e0e0e0', 'X': 'a8a8a8', 'D': '6e6e6e', 'k': '242022', '_shadow': _S}, None, [
        'HHkHHkHH', 'HXkHXkHX', 'XDkXDkXD', 'kkkkkkkD', 'HHHHHXkX', 'XXXXXDkX', '.XXXXXXD', '..XXXDD.']),
    'colossus': ('Colossus', 'cursed', 3, {'H': 'e8d8b0', 'X': 'b8a478', 'D': '6a5a3c', 'k': '2a2216', 'O': 'ff7a1a', '_shadow': _S}, None, [
        '.HHXXXD.', '.HXXXXD.', '.kkkkkk.', '.OOXXOO.', '.HXHXXD.', '.HXHXXD.', '.XkkkkD.', '.XXXXDD.']),
    'overdrive': ('Overdrive', 'cursed', 3, {'Y': 'fff0a0', 'O': 'ff9a2a', 'R': 'f03a1a', 'n': '9a6a3a', 'N': '6e4a24', '_shadow': _S}, None, [
        '.YYOO...', '..YYOOn.', '....nOO.', '...nN.OO', '..nN..OR', '.nN...OR', 'nN.....R', 'N.......']),
    'gambler': ('Gambler', 'cursed', 3, {'W': 'ffffff', 'w': 'b0a8b0', 'k': '141014', '_shadow': _S}, None, [
        'WWWWWWWw', 'WkWWWkWw', 'WWWWWWWw', 'WWWkWWWw', 'WWWWWWWw', 'WkWWWkWw', 'WWWWWWWw', 'wwwwwwww']),
    'berserk': ('Berserk', 'cursed', 3, {'R': 'ff2a2a', 'Y': 'ffe27a', 'r': 'a81218', 'W': 'ffffff', 'w': 'c8c0b8', '_shadow': _S}, None, [
        'R......R', 'RR....RR', 'RYR..RYR', '.RR..RR.', '........', 'WWWWWWWW', 'WwWwWwWw', '.W.W.W.W']),
    'necromancer': ('Necromancer', 'cursed', 3, {'W': 'f0ecdc', 'w': 'a8a294', 'k': '141014', 'B': '3ab8ff', 'C': 'c8f6ff', '_shadow': _S}, None, [
        '..B..B..', '.BB..BB.', 'WWWWWWWw', 'WBBWWBBw', 'WCBWWBCw', 'WWWkkWWw', '.WWWWWw.', '.W.WW.w.']),
    'veinstrike': ('Veinstrike', 'legendary', 3, {'H': 'ffffff', 'X': 'c8d4dc', 'D': '7a8a96', 'G': 'ffc21a', 'g': 'c9a23a', 'n': '8a5a30', '_shadow': '0a0806'}, None, [
        '.....HHX', '....HGGX', '...HXGXD', '..HGGXD.', 'g.HGXD..', '.gHXD...', '.ngg....', 'n..g....']),
    'quicksand': ('Quicksand', 'epic', 4, {'H': 'fff0c0', 'S': 'e8d090', 's': 'b89858', '_shadow': '0a0806'}, None, [
        '..HHHS..', '.H....S.', 'H..HS..S', 'H.H..S.S', 'H.S.sS.s', 'S..s..s.', '.S...s..', '..sss...']),
    'echo': ('Echo', 'legendary', 1, {'W': 'ffffff', 'P': 'd8a0ff', 'p': 'a060e0', 'q': 'c07aff', '_shadow': '0a0610'}, None, [
        '.....q..', '...P..q.', '....P..q', 'WW..P..q', 'WP..P..q', '....P..q', '...P..q.', '.....q..']),
}
ORDER = list(RUNES)

# -- the Cursed name colour and gem (7x7, rune:glyphs) ----------------------------
NAME_COLOUR = 'e8323c'  # red, readable on a dark tooltip, far from Legendary gold and Epic pink
GEM_RAMP = ('6e0f16', 'a81c24', NAME_COLOUR, 'ff9a90')
GEM = ['...H...', '..HX.M.', '.HX.XM.', 'HXX.XMD', '.X.XXD.', '.M.XD..', '...D...']

# -- the Cursed Cache: the same coffer as caches.py, black with dark red bands and a red seal ----------------
CACHE = [
    '................',
    '................',
    '.oooooooooooooo.',
    '.oHLLALLLLALLDo.',
    '.oLMMaMMMMaMMDo.',
    '.oLMMaMMMMaMMDo.',
    '.oAAAAATTAAAAAo.',
    '.oeeeeSTSSeeeeo.',
    '.oLMMaSSSsaMMDo.',
    '.oLMMaMssMaMMDo.',
    '.oLMMaMMMMaMMDo.',
    '.oLMMaMMMMaMMDo.',
    '.oDDDeDDDDeDDDo.',
    '.oooooooooooooo.',
    '................',
    '................',
]
CACHE_KEY = {'o': '070506', 'H': '4a4046', 'L': '352d32', 'M': '231d20', 'D': '141012',
             'A': 'a01820', 'a': '7a1218', 'e': '4a0a0e'}
# the seal beats, embers rise around the coffer
CACHE_EMBERS = [(0, 6, 0), (15, 10, 3), (12, 1, 6), (0, 13, 8), (15, 4, 10), (4, 1, 4), (8, 15, 1)]


def cache_frame(f):
    b = (1 - math.cos(2 * math.pi * f / FRAMES)) / 2
    seal = [('ff8a6a', 'cf2426', '8f1419'), ('ffb090', 'ff4a36', 'cf2426'), ('ffe0d0', 'ff6242', 'e8323c')][min(2, int(b * 3))]
    p = Pix().grid(CACHE, dict(CACHE_KEY, T=seal[0], S=seal[1], s=seal[2]))
    for x, y, s in CACHE_EMBERS:
        age = (f - s) % FRAMES
        if age < 5:
            p.set(x, max(0, y - age // 2), GLOW[[3, 4, 3, 2, 1][age]])
    return p


def cache_frames():
    return [cache_frame(f) for f in range(FRAMES)]

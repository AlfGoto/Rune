"""Combat & Archery wands (docs/jobs/combat-archery.md, issue #823). Needs no vanilla assets.
Export: python3 tools/texture-gen/export_all.py wands

Rune wand textures (16x16, vanilla item style). Staff on the vanilla stick diagonal,
crystal tip in the Rarity colour. Coordinates: a = position along the staff (0 bottom-left
-> 15 top-right), d = offset across it (-1 = upper-left, lit side; +1 = lower-right, shadow)."""
from PIL import Image
import sys, os

def hx(s): return tuple(int(s[i:i+2], 16) for i in (0, 2, 4)) + (255,)

# ramps: [outline, dark, mid, light, highlight]
R = {
    'stick':   ['281e0b', '493615', '684e1e', '896727', 'a98235'],
    'darkoak': ['140d06', '3a2411', '492f17', '4f3218', '664713'],
    'spruce':  ['2a1a0c', '4a2f17', '5c3a1d', '7a5230', '8d6239'],
    'blaze':   ['571e00', 'bf5a00', 'ffc040', 'fff32d', 'fff0a0'],
    'obsid':   ['08050e', '150d22', '22163a', '33235a', '4a3680'],
    'iron':    ['444444', '6b6b6b', '969696', 'bebebe', 'ffffff'],
    'gold':    ['571e00', 'b9931c', 'f5cc27', 'fee048', 'fffd90'],
    'leather': ['3b1f0e', '5e3315', '7d4520', '9c5a2c', 'b06c36'],
    'amethyst':['2e1352', '53289a', '8a52d1', 'b98af0', 'e2ccff'],
    # crystals by Rarity
    'white':   ['5a5a66', '9a9aa8', 'c9c9d4', 'e9e9f1', 'ffffff'],
    'green':   ['0a4a1c', '178a3a', '2fc455', '6df08b', 'c8ffd4'],
    'aqua':    ['0b4a48', '128a82', '2ccfc0', '4aedd9', 'd2fff9'],
    'purple':  ['3a1366', '6a2fae', 'a45be6', 'd29bff', 'f6e8ff'],
    'gcrys':   ['6a3c00', 'c08a12', 'f5cc27', 'fee048', 'fffbd0'],
    'tear':    ['4f6a70', '8fb3b8', 'cfeef2', 'ecfdff', 'ffffff'],
    'ghast':   ['7b7b7b', 'b8b8b8', 'dcdcdc', 'f0f0f0', 'ffffff'],
    'fire':    ['5a1300', 'b8320a', 'ff6a00', 'ffb000', 'fff08a'],
    'feather': ['4a0b00', '9c1c08', 'd93a10', 'ff7a1a', 'ffc04a'],
}
R = {k: [hx(c) for c in v] for k, v in R.items()}

def ad(x, y):
    return (x - y + 15) / 2.0, x + y - 15        # along, across

class Sprite:
    def __init__(self):
        self.px = {}
    def put(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16: self.px[(x, y)] = c
    def shaft(self, ramp, a0, a1, wrap=None):
        """vanilla stick look: 3 px per row (d = -1 mid, 0 light, +1 outline-dark)"""
        r = R[ramp]
        for y in range(16):
            for x in range(16):
                a, d = ad(x, y)
                if a0 <= a <= a1 and -1 <= d <= 1:
                    self.put(x, y, {-1: r[2], 0: r[3], 1: r[0]}[d])
        # bottom cap
        for y in range(16):
            for x in range(16):
                a, d = ad(x, y)
                if a0 - 0.6 <= a < a0 and -1 <= d <= 1: self.put(x, y, r[1])
    def band(self, ramp, a0, a1, dmin, dmax, outline=True):
        """a solid part: lit on the upper-left, outlined"""
        r = R[ramp]; cells = []
        for y in range(16):
            for x in range(16):
                a, d = ad(x, y)
                if a0 <= a <= a1 and dmin <= d <= dmax: cells.append((x, y, d))
        S = {(x, y) for x, y, _ in cells}
        for x, y, d in cells:
            edge = outline and any((x + dx, y + dy) not in S for dx, dy in ((1, 0), (0, 1), (1, 1)))
            if edge and d >= 0: c = r[0]
            elif d < 0: c = r[3]
            elif d == 0: c = r[2]
            else: c = r[1]
            self.put(x, y, c)
    def crystal(self, ramp, ac, la, wd, hl=True):
        """elongated shard along the staff axis"""
        r = R[ramp]; S = set()
        for y in range(16):
            for x in range(16):
                a, d = ad(x, y)
                if abs(a - ac) / la + abs(d) / wd <= 1.0: S.add((x, y))
        for (x, y) in S:
            a, d = ad(x, y)
            out = any((x + dx, y + dy) not in S for dx, dy in ((1, 0), (0, -1), (1, -1), (-1, 0), (0, 1)))
            if out: c = r[0] if d >= 0 or a > ac + la * 0.5 else r[1]
            elif d < 0: c = r[3]
            elif d == 0: c = r[2]
            else: c = r[1]
            self.put(x, y, c)
        if hl:   # glint on the lit face, a bit below the tip
            best = min(((x, y) for (x, y) in S if ad(x, y)[1] < 0 and not any(
                (x + dx, y + dy) not in S for dx, dy in ((1, 0), (0, -1), (-1, 0), (0, 1)))),
                key=lambda p: abs(ad(*p)[0] - (ac + la * 0.25)), default=None)
            if best: self.put(*best, r[4])
    def at(self, a, d):
        """pixel nearest to (along, across)"""
        x = round((2 * a - 15 + d + 15) / 2.0); y = round((d + 15 - (2 * a - 15)) / 2.0)
        return x, y
    def dot(self, a, d, ramp, i):
        self.put(*self.at(a, d), R[ramp][i])
    def image(self):
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for (x, y), c in self.px.items(): im.putpixel((x, y), c)
        return im

# ---------------------------------------------------------------- the wands
def apprentice():            # Common: a stick, a blaze-rod collar, a small quartz shard
    s = Sprite()
    s.shaft('stick', 1, 10)
    s.band('blaze', 9.5, 10.5, -1, 1)
    s.crystal('white', 12.6, 2.8, 2.6)
    return s

def adept():                 # Uncommon: spruce, leather grip wrap, iron collar, green shard
    s = Sprite()
    s.shaft('spruce', 1, 10)
    for a in (3, 4, 5):      # leather wrap: alternating turns
        s.band('leather', a - 0.25, a + 0.25, -1, 1, outline=False)
    s.band('iron', 9.0, 10.5, -1, 1)
    s.crystal('green', 12.4, 3.2, 3.0)
    return s

def arcane():                # Rare: dark oak, gold setting with two prongs, sharper aqua gem
    s = Sprite()
    s.shaft('darkoak', 1, 9.5)
    s.band('iron', 3.5, 4.5, -1, 1, outline=False)                 # metal ferrule
    s.band('gold', 8.5, 10.0, -2, 2)                               # setting
    s.crystal('aqua', 12.4, 3.6, 3.0)
    for a in (10.5, 11.0):                                         # prongs
        s.dot(a, -3, 'gold', 3); s.dot(a, 3, 'gold', 0)
    s.dot(9.2, 0, 'aqua', 3)                                       # small gem in the setting
    return s

def archmage():              # Epic: obsidian staff, amethyst inlays, a dark fork cradling the shard
    s = Sprite()
    s.shaft('obsid', 1, 9.0)
    for a in (2.5, 5.0, 7.5): s.dot(a, 0, 'amethyst', 3)
    s.band('iron', 3.6, 4.2, -1, 1, outline=False)
    s.band('obsid', 8.5, 9.8, -2, 2)
    for a in (9.5, 10.5, 11.5, 12.5):                              # fork arms
        s.dot(a, -3, 'obsid', 3 if a < 12 else 2); s.dot(a, 3, 'obsid', 0)
    s.dot(13.0, -3, 'amethyst', 3); s.dot(13.0, 3, 'amethyst', 1)  # amethyst tips
    s.crystal('purple', 12.2, 3.4, 3.0)
    return s

def starfall():              # Legendary: obsidian + gold filigree, gold star finial, gold shard, gem
    s = Sprite()
    s.shaft('obsid', 1, 9.0)
    for i, a in enumerate((1.5, 2.5, 3.5, 4.5, 5.5, 6.5, 7.5)):   # spiral filigree
        s.dot(a, (-1, 0, 1)[i % 3], 'gold', 3 if i % 3 != 2 else 1)
    s.band('gold', 8.3, 9.8, -2, 2)
    s.dot(9.0, 0, 'aqua', 3)                                       # gem
    for a in (10.0, 11.0): s.dot(a, -3, 'gold', 3); s.dot(a, 3, 'gold', 1)
    s.dot(10.5, -3, 'gold', 4); s.dot(10.5, 3, 'gold', 2)          # star points
    s.crystal('gcrys', 12.4, 3.6, 3.0)
    s.put(15, 0, R['gold'][4])                                     # star glint at the tip
    return s

def ghast_wand():            # Relic: blaze rod, ghast tear held by pale ghast tentacles
    s = Sprite()
    s.shaft('blaze', 1, 9.5)
    s.band('ghast', 8.8, 10.2, -2, 2)
    for a in (7.5, 8.0): s.dot(a, -2, 'ghast', 2); s.dot(a, 2, 'ghast', 1)   # dangling tentacles
    s.dot(9.4, -1, 'feather', 1); s.dot(9.4, 1, 'feather', 1)                # ghast eyes
    s.crystal('tear', 12.5, 3.0, 3.0)
    return s

def sunfire():               # Fused (Phoenix Bow + Ghast Wand): blaze rod + gold, flame shard, fire feathers
    s = Sprite()
    s.shaft('blaze', 1, 9.0)
    for a in (2.5, 4.5, 6.5): s.dot(a, -1, 'gold', 3); s.dot(a + 0.5, 1, 'gold', 1)
    s.band('gold', 8.3, 9.8, -2, 2)
    s.dot(9.0, 0, 'tear', 3)                                       # the ghast tear, set in gold
    for a, d, i in ((9.5, -3, 2), (10.0, -4, 3), (11.0, -4, 4), (9.5, 3, 1), (10.0, 4, 2), (11.0, 4, 3)):
        s.dot(a, d, 'feather', i)                                  # two flaring feathers
    s.crystal('fire', 12.4, 3.6, 3.0)
    return s

# Sunfire animation (Fused Relic, docs/art-direction.md, "Relic animations"): a wave of heat climbs the flame shard,
# the feather tips flicker, and one ember rises off them. Frame 0 = the still.
SUNFIRE_WAVE = [[(10, 4), (11, 4)], [(11, 3), (12, 3)], [(11, 2), (12, 2), (13, 2)], [(12, 1), (13, 1), (14, 1)], []]
SUNFIRE_TIPS = [(9, 2), (8, 3), (13, 6)]
SUNFIRE_EMBER = [(8, 2), (7, 1), (7, 0), None, None]

def sunfire_frames():
    still = sunfire().image()
    frames = [still]
    for i in range(5):
        f = still.copy()
        for x, y in SUNFIRE_WAVE[i]:
            hot = R['fire'][4] if still.getpixel((x, y)) in (R['fire'][3], R['fire'][2]) else R['fire'][3]
            f.putpixel((x, y), hot)
        for k, (x, y) in enumerate(SUNFIRE_TIPS):              # the tips take turns: bright, then deep red
            f.putpixel((x, y), R['feather'][4 if (i + k) % 3 == 0 else 2 if (i + k) % 3 == 1 else 3])
        if SUNFIRE_EMBER[i]:
            f.putpixel(SUNFIRE_EMBER[i], R['fire'][3 if i < 2 else 2])
        frames.append(f)
    return frames

WANDS = [
    ('apprentice_wand', "Apprentice Wand", 'Common',    '#FFFFFF', apprentice, 'Stick, blaze-rod collar, small quartz shard'),
    ('adept_wand',      "Adept Wand",      'Uncommon',  '#55FF55', adept,      'Spruce, leather grip wrap, iron collar, green shard'),
    ('arcane_wand',     "Arcane Wand",     'Rare',      '#55FFFF', arcane,     'Dark oak, gold setting with prongs + a gem, longer aqua shard'),
    ('archmage_wand',   "Archmage Wand",   'Epic',      '#FF55FF', archmage,   'Obsidian, amethyst inlays, a dark fork holding the purple shard'),
    ('starfall_wand',   "Starfall Wand",   'Legendary', '#FFAA00', starfall,   'Obsidian + gold filigree, gold star finial, gem, gold shard'),
    ('ghast_wand',      "Ghast Wand",      'Relic',     '#FFAA00', ghast_wand, 'Blaze rod, ghast head and tentacles holding a ghast tear'),
    ('sunfire',         "Sunfire",         'Fused',     '#FFAA00', sunfire,    'Blaze rod + gold, set ghast tear, fire feathers, flame shard'),
]

if __name__ == '__main__':
    out = sys.argv[1]; os.makedirs(out, exist_ok=True)
    sheet = Image.new('RGBA', (16 * len(WANDS), 16), (0, 0, 0, 0))
    for i, (wid, *_rest) in enumerate(WANDS):
        im = _rest[3]().image(); im.save(f'{out}/{wid}.png')
        sheet.paste(im, (16 * i, 0))
    sheet.save(f'{out}/wands_sheet.png')
    big = sheet.resize((sheet.width * 8, 128), Image.NEAREST)
    bg = Image.new('RGBA', big.size, (139, 139, 139, 255)); bg.alpha_composite(big); bg.save(f'{out}/preview.png')

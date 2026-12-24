"""Font glyph icons: one 7x7 gem per Rarity, drawn in the Rarity's name colour (font rune:glyphs).

Shapes grow with Rarity: Common pebble, Uncommon rhombus, Rare cut gem, Epic crystal cluster, Legendary crown.
Cells are 8x8 (row 7 empty = below the baseline); the font uses height 8, ascent 7 like vanilla text.
"""
from PIL import Image
from pix import hx
import cursed

# Rarity name colours (vanilla chat colours) as 4-tone ramps: dark, mid, light (= the name colour), highlight
RAMPS = {
    'common': ('8c8c8c', 'bdbdbd', 'e8e8e8', 'ffffff'),
    'uncommon': ('1f8a1f', '3cc43c', '55ff55', 'c4ffc4'),
    'rare': ('1f8f8f', '3cc9c9', '55ffff', 'd4ffff'),
    'epic': ('8f2a8f', 'cc44cc', 'ff55ff', 'ffd0ff'),
    'legendary': ('a35f00', 'db8700', 'ffaa00', 'ffe39a'),
}
RAMPS['cursed'] = cursed.GEM_RAMP  # its own tier, outside the five Rarities: always last
RARITIES = list(RAMPS)
# H highlight, X light, M mid, D dark
SHAPES = {
    'common': ['.......', '..HXX..', '.HXXXM.', '.XXXMM.', '.XXMMD.', '..MDD..', '.......'],
    'uncommon': ['...H...', '..HXX..', '.HXXXM.', 'HXXXXMD', '.XXXMD.', '..XMD..', '...D...'],
    'rare': ['.......', '.HHXXM.', 'HHXXXMD', '.XXXMD.', '..XMD..', '...D...', '.......'],
    'epic': ['...H...', '..HXM.H', '.HXXMHM', '.HXXMXM', 'HXXXMXD', 'HXXMMDD', '.MMMDD.'],
    'legendary': ['.......', 'H..X..M', 'HX.H.XM', 'HXXXXXM', 'HXXXXXM', 'MDDDDDD', '.......'],
}
SHAPES['cursed'] = cursed.GEM  # a gem split in two
FIRST_CHAR = 0xE000  # private use:  common ..  legendary


def icon(rarity):
    d, m, l, h = (hx(c) for c in RAMPS[rarity])
    key = {'H': h, 'X': l, 'M': m, 'D': d}
    im = Image.new('RGBA', (8, 8), (0, 0, 0, 0))
    for y, row in enumerate(SHAPES[rarity]):
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), key[ch])
    return im


def strip():
    """All 6 icons (5 Rarities, then Cursed) side by side: one bitmap provider row."""
    im = Image.new('RGBA', (8 * len(RARITIES), 8), (0, 0, 0, 0))
    for i, r in enumerate(RARITIES):
        im.paste(icon(r), (8 * i, 0))
    return im


def chars():
    return ''.join(chr(FIRST_CHAR + i) for i in range(len(RARITIES)))


# ---------------------------------------------------------------- Job icons
# A mini vanilla tool per Job, read from iron_pickaxe / iron_axe shrunk to 8x8 (same 45° handle, head on top).
# H highlight, L light, M mid, D dark (iron head); w handle (vanilla stick brown). Same cell as the gems.
JOB_RAMP = {'H': 'ffffff', 'L': 'd8d8d8', 'M': 'a8a8a8', 'D': '6b6b6b', 'w': '8f6a3a', 'F': 'f4f1e8', 'f': 'bdb6a2'}  # F/f: feather
JOB_SHAPES = {
    # arc head with the long prong down the right, short tip on the left, handle under the arc
    'mining': ['..HLLM..', '.L...wM.', '....w..M', '...w...M', '..w....D', '.w......', 'w.......', '........'],
    # wedge blade on the upper-left side of the handle's top, edge lit
    'woodcutting': ['...HL...', '..HLLM..', '.HLLLMw.', '.DDLMw..', '...Dw...', '...w....', '..w.....', '.w......'],
    # iron shovel: rounded blade on the upper right, same 45° handle
    'excavation': ['....HLL.', '...HLLMD', '...LLMD.', '...w....', '..w.....', '.w......', 'w.......', '........'],
    # iron boot with a feather tucked in at the top
    'agility': ['..HLM.FF', '..HLM.Ff', '..LLM.f.', '..LLM...', '..LMDD..', '.HLLLMD.', '.LMMMMD.', '.DDDDDD.'],
    # iron hoe: flat blade on top that hooks down on the left, same 45° handle
    'farming': ['.HLLLMw.', 'HD...w..', 'D...w...', '...w....', '..w.....', '.w......', 'w.......', '........'],
    # vanilla fishing rod: the rod on the same diagonal, its line (f) hanging from the tip, the hook (M/D) at the end
    'fishing': ['......ww', '.....w.f', '....w..f', '...w...f', '..w....f', '.w...M.f', 'w.....D.', '........'],
    # iron sword: blade to the upper right, guard across the same 45° handle
    'combat': ['......HL', '.....HLM', '....HLM.', '.M.HLM..', '..MLM...', '..wM....', '.w..M...', 'w.......'],
    # bow: wooden limbs, iron grip, string (f) on the diagonal
    'archery': ['...wwww.', '.MM...f.', '.M...f..', 'w...f...', 'w..f....', 'w.f.....', 'wf......', '........'],
}
JOBS = list(JOB_SHAPES)  # font order:  mining,  woodcutting,  excavation,  agility,  farming,  fishing,  combat,  archery (new Jobs are appended)
JOB_FIRST_CHAR = 0xE010


def job_icon(job):
    im = Image.new('RGBA', (8, 8), (0, 0, 0, 0))
    for y, row in enumerate(JOB_SHAPES[job]):
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), hx(JOB_RAMP[ch]))
    return im


def job_strip():
    im = Image.new('RGBA', (8 * len(JOBS), 8), (0, 0, 0, 0))
    for i, j in enumerate(JOBS):
        im.paste(job_icon(j), (8 * i, 0))
    return im


def job_chars():
    return ''.join(chr(JOB_FIRST_CHAR + i) for i in range(len(JOBS)))

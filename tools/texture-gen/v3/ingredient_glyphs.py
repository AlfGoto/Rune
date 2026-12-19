"""Item glyphs for the recipe grid in the Codex Job page tooltip (font rune:glyphs, private use from U+E100).

One 8x8 glyph per Rune item texture, shrunk from the exported 16x16 PNG (same cell as the Rarity and Job icons:
bitmap height 8, ascent 7). The order is the sorted item id; it is written to
src/main/resources/glyphs/ingredients.txt, which the plugin reads (Glyphs.item). Vanilla items have no glyph
here (no vanilla textures in the repo): the grid shows their name instead.
"""
import os
from PIL import Image

FIRST_CHAR = 0xE100
COLUMNS = 16
# UI icons in textures/item that are not items
SKIP_PREFIXES = ('menu_', 'capacity_', 'locked_slot', 'back_button', 'rune_cache_', 'rune_codex')


def item_ids(pack):
    folder = os.path.join(pack, 'textures', 'item')
    ids = []
    for name in sorted(os.listdir(folder)):
        if name.endswith('.png') and not name.startswith(SKIP_PREFIXES):
            ids.append(name[:-4])
    return ids


def glyph(path):
    im = Image.open(path).convert('RGBA')
    if im.height != im.width:          # animated texture: first frame
        im = im.crop((0, 0, im.width, im.width))
    return im.resize((8, 8), Image.BOX)


def sheet(pack, ids):
    rows = (len(ids) + COLUMNS - 1) // COLUMNS
    out = Image.new('RGBA', (8 * COLUMNS, 8 * rows), (0, 0, 0, 0))
    for i, item in enumerate(ids):
        g = glyph(os.path.join(pack, 'textures', 'item', item + '.png'))
        out.paste(g, (8 * (i % COLUMNS), 8 * (i // COLUMNS)))
    return out


def chars(count):
    """The bitmap rows of the font provider: COLUMNS chars per row, padded with U+0000 (no glyph)."""
    rows = []
    for start in range(0, count, COLUMNS):
        row = ''.join(chr(FIRST_CHAR + i) for i in range(start, min(count, start + COLUMNS)))
        rows.append(row + '\u0000' * (COLUMNS - len(row)))
    return rows

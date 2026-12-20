"""Transmutation menu (D22, D23; design ticket #662): opened by right-clicking a vanilla enchanting table.

3 different Runes of the same Rarity go in the 3 inputs, Transmute gives 1 random other Rune of that Rarity.
Look: an enchanting table room. Obsidian floor, the table's red cloth in the
middle with a floating open book, purple enchanting glyphs flowing from the 3 inputs into the book and
from the book to the output.

Slots (6-row chest, 0..53):
  inputs   10, 20, 28   (an arrowhead pointing at the book: cut out, amethyst sockets like the Runes altar)
  output   25           (column 7, cut out, gold ring)
  button   39, 40, 41   (row 4, drawn plaque; 3 invisible items carry the click)
  hint     row 5 plaque, live text only (no slot)
Live (MenuCanvas): title y 6 centred; button label centred in the plaque (y 95); hint small text y 114 centred;
`transmutation_glow` at (GLOW_X, GLOW_Y) when the 3 inputs are valid.
The player puts a Rune in by clicking it in their inventory (first empty input); clicking an input gives it back.
"""
import math
import os
from PIL import Image, ImageDraw
from menus import Board, ramp, rgba, slot_xy, MC, W, H

INPUTS = [10, 20, 28]
OUTPUT = 25
BUTTON = [39, 40, 41]
GLOW_X, GLOW_Y = 59, 87
BOOK_CX, BOOK_CY = 88, 58

CLOTH = [(88, 22, 44, 255), (116, 29, 50, 255), (127, 7, 40, 255), (162, 41, 41, 255)]
CYAN = [(44, 205, 177, 255), (74, 237, 209, 255), (162, 246, 231, 255)]
GLYPHS = [  # 3x3 enchanting-table glyphs (Standard Galactic look)
    ['#.#', '.#.', '#..'], ['###', '..#', '.#.'], ['#..', '###', '..#'], ['.#.', '#.#', '.#.'],
    ['##.', '..#', '##.'], ['#.#', '#.#', '.#.'], ['.##', '#..', '.##'], ['#..', '#.#', '###'],
]


def glyph(d, x, y, k, colour):
    for gy, row in enumerate(GLYPHS[k % len(GLYPHS)]):
        for gx, c in enumerate(row):
            if c == '#':
                d.point((x + gx, y + gy), fill=colour)


def stream(d, p0, p1, bend, seed, am):
    """A curved line of glyphs from p0 to p1 (quadratic curve), brighter towards the end."""
    (x0, y0), (x1, y1) = p0, p1
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2 + bend
    n = max(3, int(math.dist(p0, p1) / 7))
    for i in range(n):
        t = (i + 0.5) / n
        x = (1 - t) ** 2 * x0 + 2 * (1 - t) * t * cx + t * t * x1
        y = (1 - t) ** 2 * y0 + 2 * (1 - t) * t * cy + t * t * y1
        c = am[2] if t < 0.4 else am[3] if t < 0.8 else (236, 214, 255, 255)
        glyph(d, int(x) - 1, int(y) - 1, seed + i, c)
        if i % 2 == 0:   # a faint dot trail between glyphs
            d.point((int(x) + 3, int(y) + 1), fill=am[1])


def open_book(d):
    """The floating enchanting book, open, seen from the front (30 x 15)."""
    par, le, gold = ramp('parchment'), ramp('leather'), ramp('gold')
    cx, cy = BOOK_CX, BOOK_CY
    d.polygon([(cx - 16, cy - 3), (cx - 1, cy + 1), (cx - 1, cy + 9), (cx - 16, cy + 5)], fill=le[1], outline=le[0])  # covers
    d.polygon([(cx + 15, cy - 3), (cx, cy + 1), (cx, cy + 9), (cx + 15, cy + 5)], fill=le[1], outline=le[0])
    d.polygon([(cx - 14, cy - 5), (cx - 1, cy - 1), (cx - 1, cy + 7), (cx - 14, cy + 3)], fill=par[3], outline=par[1])  # pages
    d.polygon([(cx + 13, cy - 5), (cx, cy - 1), (cx, cy + 7), (cx + 13, cy + 3)], fill=par[2], outline=par[1])
    for row in range(3):                                          # text lines, following the page slant
        y = cy - 2 + row * 2
        d.line((cx - 12, y, cx - 4, y + 2), fill=par[0])
        d.line((cx + 3, y + 2, cx + 11, y), fill=par[0])
    d.line((cx - 1, cy - 1, cx - 1, cy + 8), fill=le[0]); d.line((cx, cy - 1, cx, cy + 8), fill=le[0])  # spine
    d.point((cx - 1, cy + 9), fill=gold[2])


def background():
    b = Board(); d = b.d
    ob, am, gold, ds = ramp('obsidian'), ramp('amethyst'), ramp('gold'), ramp('deepslate')
    d.rectangle((4, 3, 171, 127), fill=(22, 17, 32, 255), outline=(10, 8, 14, 255))
    for yy in range(20, 127, 12):                                # obsidian floor tiles
        d.line((5, yy, 170, yy), fill=(30, 23, 44, 255))
    for xx in range(16, 170, 24):
        d.line((xx, 16, xx, 126), fill=(30, 23, 44, 255))

    # the table's red cloth under the book, with cyan diamonds at the corners
    cx0, cy0, cx1, cy1 = 63, 36, 113, 84
    d.rectangle((cx0, cy0, cx1, cy1), fill=CLOTH[1], outline=CLOTH[0])
    d.rectangle((cx0 + 2, cy0 + 2, cx1 - 2, cy1 - 2), outline=CLOTH[2])
    d.line((cx0 + 1, cy0 + 1, cx1 - 1, cy0 + 1), fill=CLOTH[3])
    for (px, py) in ((cx0 + 4, cy0 + 4), (cx1 - 4, cy0 + 4), (cx0 + 4, cy1 - 4), (cx1 - 4, cy1 - 4)):
        d.polygon([(px, py - 2), (px + 2, py), (px, py + 2), (px - 2, py)], fill=CYAN[1], outline=CYAN[0])
        d.point((px, py - 1), fill=CYAN[2])

    # a faint ritual circle under the book
    d.ellipse((BOOK_CX - 21, BOOK_CY - 19, BOOK_CX + 21, BOOK_CY + 19), outline=(70, 40, 100, 255))
    d.ellipse((BOOK_CX - 18, BOOK_CY - 16, BOOK_CX + 18, BOOK_CY + 16), outline=CLOTH[0])

    open_book(d)

    # glyph streams: 3 inputs -> book -> output
    for k, i in enumerate(INPUTS):
        x, y = slot_xy(i)
        stream(d, (x + 21, y + 9), (BOOK_CX - 17, BOOK_CY + 2), (6, 0, -6)[k], 3 * k, am)
    ox, oy = slot_xy(OUTPUT)
    stream(d, (BOOK_CX + 17, BOOK_CY + 2), (ox - 4, oy + 9), -4, 11, am)

    # input sockets (amethyst rim) and the output altar (gold)
    for i in INPUTS:
        x, y = slot_xy(i)
        d.ellipse((x - 4, y - 4, x + 21, y + 21), fill=am[0])
        d.ellipse((x - 3, y - 3, x + 20, y + 20), fill=ds[0])
        d.arc((x - 4, y - 4, x + 21, y + 21), 200, 340, fill=am[2])
        b.hole(i, 'amethyst')
    x, y = slot_xy(OUTPUT)
    d.rectangle((x - 4, y - 4, x + 21, y + 21), fill=gold[0], outline=(10, 8, 14, 255))
    d.rectangle((x - 3, y - 3, x + 20, y + 20), fill=gold[1])
    d.line((x - 3, y - 3, x + 20, y - 3), fill=gold[3])
    for gx in (x - 2, x + 19):                                   # small gold brackets
        d.point((gx, y - 6), fill=gold[2]); d.point((gx, y + 23), fill=gold[2])
    b.hole(OUTPUT, 'gold')

    # Transmute button: an obsidian plaque with an amethyst bevel over slots 39-41 (label is live)
    bx, by = slot_xy(BUTTON[0]); bx1 = bx + 18 * len(BUTTON) - 1; by1 = by + 17
    d.rectangle((bx, by, bx1, by1), fill=ob[1], outline=(10, 8, 14, 255))
    d.line((bx + 1, by + 1, bx1 - 1, by + 1), fill=am[1]); d.line((bx + 1, by + 1, bx + 1, by1 - 1), fill=am[1])
    d.line((bx + 1, by1 - 1, bx1 - 1, by1 - 1), fill=ob[0]); d.line((bx1 - 1, by + 1, bx1 - 1, by1 - 1), fill=ob[0])
    for gx in (bx + 3, bx1 - 5):
        glyph(d, gx, by + 7, gx, am[0])

    # hint plaque (row 5): live small text only
    d.rectangle((24, 110, 151, 122), fill=(16, 12, 24, 255), outline=(10, 8, 14, 255))
    d.line((25, 111, 150, 111), fill=(36, 28, 50, 255))
    return b.done()


def glow():
    """The button lit when the 3 inputs are valid (drawn live at GLOW_X, GLOW_Y over the plaque)."""
    am, gold = ramp('amethyst'), ramp('gold')
    w, h = 18 * len(BUTTON) + 4, 22
    im = Image.new('RGBA', (w, h), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, w - 1, h - 1), outline=am[1])
    d.rectangle((1, 1, w - 2, h - 2), outline=am[3])
    d.rectangle((3, 3, w - 4, h - 4), fill=(92, 52, 150, 255))
    d.line((3, 3, w - 4, 3), fill=am[3]); d.line((3, 3, 3, h - 4), fill=am[2])
    d.line((3, h - 4, w - 4, h - 4), fill=am[0]); d.line((w - 4, 3, w - 4, h - 4), fill=am[0])
    for gx in (5, w - 8):
        glyph(d, gx, 9, gx, am[3])
    for sx, sy in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        d.point((sx, sy), fill=gold[3])
    return im


ASSETS = {'transmutation': background, 'transmutation_glow': glow}

if __name__ == '__main__':
    import sys
    out = sys.argv[1] if len(sys.argv) > 1 else '.'
    for name, f in ASSETS.items():
        f().save(os.path.join(out, name + '.png'))

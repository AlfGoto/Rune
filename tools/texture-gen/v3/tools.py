"""Pickaxes and axes: declarative list -> 16x16 PNGs."""
import os
from pix import Pix, OUT, item, darken, hx
from palettes import R
from kit import (base, apply_rarity, honeycomb, recolor_cells, cells_handle, cells_knot, cells_grip, cells_pommel, finial, double_bit,
                 heavy_head, SHOVEL_HANDLE, SHOVEL_INSIDE, OUT as OUTLINE)

COPPER = [('copper', ''), ('copper_exposed', 'exposed_'), ('copper_weathered', 'weathered_'), ('copper_oxidized', 'oxidized_')]

# (file, display, rarity, head, options)
PICKAXES = [
    ('flint_pickaxe', 'Flint Pickaxe', 'common', 'flint', {'knot': 'string'}),
    ('coal_pickaxe', 'Coal Pickaxe', 'common', 'coal', {'knot': 'cobble'}),
    ('ironbound_pickaxe', 'Ironbound Pickaxe', 'uncommon', 'iron', {}),
    ('lichen_pickaxe', 'Lichen Pickaxe', 'uncommon', 'moss', {'post': 'lichen'}),
    ('bone_pickaxe', 'Bone Pickaxe', 'uncommon', 'bone', {}),
    ('magnetite_pickaxe', 'Magnetite Pickaxe', 'uncommon', 'raw_iron', {'post': 'magnet'}),
    ('fiery_pickaxe', 'Fiery Pickaxe', 'rare', 'magma', {'handle': 'blaze', 'gem': 'flame'}),
    ('redstone_pickaxe', 'Redstone Pickaxe', 'rare', 'redstone', {'gem': 'redstone'}),
    ('geode_pickaxe', 'Geode Pickaxe', 'rare', 'amethyst', {'gem': 'amethyst'}),
    ('emerald_pickaxe', 'Emerald Pickaxe', 'rare', 'emerald', {'gem': 'emerald'}),
    ('prismarine_pickaxe', 'Prismarine Pickaxe', 'rare', 'prismarine', {'gem': 'sea_lantern'}),
    ('echo_pickaxe', 'Echo Pickaxe', 'rare', 'sculk', {'gem': 'soul', 'handle': 'deepslate', 'post': 'echo'}),
    ('obsidian_pickaxe', 'Obsidian Pickaxe', 'epic', 'obsidian', {'band': 'crying', 'gem': 'crying'}),
    ('tunneler', 'Tunneler', 'epic', 'redstone', {'band': 'iron', 'gem': 'redstone'}),
    ('ender_pickaxe', 'Ender Pickaxe', 'epic', 'purpur', {'band': 'ender', 'gem': 'ender'}),
    ('worldpick', 'Worldpick', 'legendary', 'emerald', {'band': 'prismarine', 'gem': 'magma', 'pommel_gem': 'sculk', 'post': 'worldpick'}),
    ('briseroc', 'Briseroc', 'legendary', 'obsidian', {'band': 'netherite', 'gem': 'crying', 'pommel_gem': 'sea_lantern'}),
    ('warden_pickaxe', 'Warden Pickaxe', 'relic', 'sculk', {'post': 'warden'}),
    ('starbreaker', 'Starbreaker', 'relic', 'star', {'post': 'star'}),
    ('worldheart', 'Worldheart', 'relic', 'sculk', {'post': 'worldheart'}),
]
for mat, pre in COPPER:
    PICKAXES.insert(3, (f'{pre}copper_pickaxe', f'{pre.replace("_", " ").title()}Copper Pickaxe', 'uncommon', mat, {}))
    PICKAXES.insert(4, (f'waxed_{pre}copper_pickaxe', f'Waxed {pre.replace("_", " ").title()}Copper Pickaxe', 'uncommon', mat, {'wax': True}))

AXES = [
    ('flint_hatchet', 'Flint Hatchet', 'common', 'flint', {'knot': 'string'}),
    ('stone_hatchet', 'Stone Hatchet', 'common', 'cobble', {'knot': 'string'}),
    ('woodsmans_axe', "Woodsman's Axe", 'uncommon', 'iron', {}),
    ('birch_axe', 'Birch Axe', 'uncommon', 'birch', {'post': 'feather'}),
    ('spruce_axe', 'Spruce Axe', 'uncommon', 'spruce', {'post': 'snow'}),
    ('poplar_axe', 'Poplar Axe', 'uncommon', 'poplar', {'post': 'poplar'}),
    ('orchard_axe', 'Orchard Axe', 'uncommon', 'iron', {'post': 'apple'}),
    ('jungle_axe', 'Jungle Axe', 'rare', 'jungle', {'edge': 'diamond', 'handle': 'jungle'}),
    ('crimson_axe', 'Crimson Axe', 'rare', 'crimson', {'edge': 'diamond', 'handle': 'crimson', 'gem': 'glow'}),
    ('warped_axe', 'Warped Axe', 'rare', 'warped', {'edge': 'diamond', 'handle': 'warped', 'gem': 'ender'}),
    ('breeze_axe', 'Breeze Axe', 'rare', 'breeze', {'handle': 'copper_exposed', 'gem': 'breeze'}),
    ('golden_bough', 'Golden Bough', 'rare', 'gold', {'handle': 'oak_log', 'gem': 'apple', 'post': 'leaf'}),
    ('acacia_axe', 'Acacia Axe', 'rare', 'acacia', {'edge': 'diamond', 'handle': 'acacia', 'gem': 'candle'}),
    ('cherry_axe', 'Cherry Axe', 'rare', 'cherry', {'edge': 'diamond', 'handle': 'cherry', 'gem': 'pink_petals'}),
    ('mangrove_axe', 'Mangrove Axe', 'rare', 'mangrove', {'edge': 'diamond', 'handle': 'mangrove', 'gem': 'moss'}),
    ('pale_oak_axe', 'Pale Oak Axe', 'rare', 'pale_oak', {'edge': 'diamond', 'handle': 'pale_oak', 'gem': 'resin'}),
    ('heartwood_axe', 'Heartwood Axe', 'epic', 'dark_oak', {'band': 'obsidian', 'gem': 'apple'}),
    ('chorus_axe', 'Chorus Axe', 'epic', 'purpur', {'band': 'ender', 'gem': 'ender'}),
    ('tempest_axe', 'Tempest Axe', 'epic', 'breeze', {'band': 'copper_oxidized', 'gem': 'breeze', 'handle': 'copper_oxidized'}),
    ('verdant_axe', 'Verdant Axe', 'epic', 'emerald', {'band': 'gold', 'gem': 'apple', 'handle': 'oak_log', 'post': 'leaf'}),
    ('yggdrasil', 'Yggdrasil', 'legendary', 'gold', {'band': 'leaves_green', 'gem': 'emerald', 'handle': 'dark_oak_log', 'pommel_gem': 'leaves_green', 'post': 'leaf'}),
    ('elder_axe', 'Elder Axe', 'legendary', 'dark_oak', {'band': 'netherite', 'gem': 'apple', 'pommel_gem': 'emerald'}),
    ('timberfall', 'Timberfall', 'relic', 'netherite', {'post': 'timberfall'}),
    ('evokers_hatchet', "Evoker's Hatchet", 'relic', 'fang', {'post': 'fang'}),
    ('creaking_axe', 'Creaking Axe', 'relic', 'pale_oak', {'post': 'creaking'}),
    ('motherroot', 'Motherroot', 'relic', 'mangrove', {'post': 'roots'}),
    ('worldfeller', 'Worldfeller', 'relic', 'netherite', {'post': 'worldfeller'}),
    ('grovewarden', 'Grovewarden', 'relic', 'pale_oak', {'post': 'grovewarden'}),
]
for mat, pre in COPPER:
    AXES.insert(3, (f'{pre}copper_axe', f'{pre.replace("_", " ").title()}Copper Axe', 'uncommon', mat, {}))
    AXES.insert(4, (f'waxed_{pre}copper_axe', f'Waxed {pre.replace("_", " ").title()}Copper Axe', 'uncommon', mat, {'wax': True}))

# Shovels: same declarative style, on the vanilla iron_shovel template (kit.py). Upgrade lines (docs/jobs/excavation.md):
#   Sturdy flint_spade > ironbound_shovel > sappers_shovel > telluric_spade     Speed stone_spade > copper_shovel > sirocco_shovel > excavator
#   Prospecting prospectors_shovel > panners_shovel > dowsers_shovel > eldorado_shovel     Lands beach + amber + fulgurite + frost + soul > gaia_shovel
SHOVELS = [
    ('flint_spade', 'Flint Spade', 'common', 'flint', {'knot': 'string'}),
    ('stone_spade', 'Stone Spade', 'common', 'cobble', {'knot': 'string'}),
    ('ironbound_shovel', 'Ironbound Shovel', 'uncommon', 'iron', {}),
    ('prospectors_shovel', "Prospector's Shovel", 'uncommon', 'iron', {'post': 'bone'}),
    ('beach_shovel', 'Beach Shovel', 'uncommon', 'sand', {'post': 'beach'}),
    ('panners_shovel', "Panner's Shovel", 'rare', 'iron', {'handle': 'bone_item', 'gem': 'raw_gold', 'post': 'sieve'}),
    ('sirocco_shovel', 'Sirocco Shovel', 'rare', 'sand', {'handle': 'breeze', 'gem': 'breeze', 'post': 'sirocco'}),
    ('amber_shovel', 'Amber Shovel', 'rare', 'amber', {'handle': 'jungle_log', 'gem': 'amber', 'edge': 'raw_gold'}),
    ('fulgurite_shovel', 'Fulgurite Shovel', 'rare', 'sand', {'gem': 'star', 'post': 'fulgurite'}),
    ('frost_shovel', 'Frost Shovel', 'rare', 'packed_ice', {'edge': 'blue_ice', 'gem': 'blue_ice'}),
    ('sappers_shovel', "Sapper's Shovel", 'epic', 'obsidian', {'band': 'crying', 'gem': 'crying'}),
    ('excavator', 'Excavator', 'epic', 'iron', {'gem': 'breeze', 'post': 'excavator'}),
    ('dowsers_shovel', "Dowser's Shovel", 'epic', 'amethyst', {'band': 'sculk', 'gem': 'echo', 'post': 'dowser'}),
    ('soul_shovel', 'Soul Shovel', 'epic', 'soul_sand', {'band': 'soul', 'gem': 'soul', 'post': 'soul'}),
    ('telluric_spade', 'Telluric Spade', 'legendary', 'netherite', {'band': 'crying', 'gem': 'dirt', 'pommel_gem': 'raw_gold'}),
    ('eldorado_shovel', 'Eldorado Shovel', 'legendary', 'gold', {'handle': 'gold', 'band': 'raw_gold', 'gem': 'raw_gold', 'pommel_gem': 'echo', 'post': 'eldorado'}),
    ('gaia_shovel', "Gaia's Shovel", 'legendary', 'iron', {'band': 'soul', 'gem': 'emerald', 'pommel_gem': 'soul', 'post': 'gaia'}),
    ('sandworm', 'Sandworm', 'relic', 'sand', {'post': 'sandworm'}),
    ('tidecarver', 'Tidecarver', 'relic', 'prismarine', {'gem': 'heart', 'post': 'tidecarver'}),
    ('rift', 'Rift', 'relic', 'deepslate', {'gem': 'magma', 'post': 'rift'}),
]
for mat, pre in COPPER:
    SHOVELS.insert(3, (f'{pre}copper_shovel', f'{pre.replace("_", " ").title()}Copper Shovel', 'uncommon', mat, {}))
    SHOVELS.insert(4, (f'waxed_{pre}copper_shovel', f'Waxed {pre.replace("_", " ").title()}Copper Shovel', 'uncommon', mat, {'wax': True}))


# --- post effects (small themed pixels) -------------------------------------
def post(p: Pix, kind, name, head):
    g = R('gold'); s = R('soul'); c = R('sculk')
    if name == 'lichen':
        l = R('lichen'); p.set(8, 3, l[3]); p.set(12, 8, l[2]); p.set(6, 3, l[2])
    elif name == 'magnet':
        p.set(5, 3, R('redstone')[2]); p.set(13, 11, R('iron')[3])
    elif name == 'echo':
        p.set(8, 3, s[3]); p.set(12, 8, s[2])
    elif name == 'worldpick':
        p.set(9, 3, R('magma')[2]); p.set(13, 9, R('sculk')[2])
    elif name == 'warden':
        # sculk head, soul-fire glow, two antennae rising from the head
        p.set(8, 3, s[3]); p.set(12, 8, s[2]); p.set(13, 9, s[1])
        p.put([(6, 1), (10, 1)], c[1]); p.put([(5, 0), (11, 0)], s[2])
        recolor_cells(p, cells_handle(kind), 'deepslate'); recolor_cells(p, cells_knot(kind), 'sculk')
        recolor_cells(p, cells_pommel(kind), 'netherite'); p.set(3, 13, s[2])
    elif name in ('star', 'worldheart'):
        core = R('diamond') if name == 'star' else s
        body = R('star') if name == 'star' else c
        # star rays around a heavy head: up, left tip, right tip, plus sparkles
        p.put([(8, 1)], body[2]); p.put([(8, 0)], core[3]); p.put([(7, 1), (9, 1)], darken(body[0], 0.45))
        p.set(4, 3, body[2]); p.set(3, 3, core[3])
        p.set(13, 12, body[2]); p.set(13, 13, core[3])
        p.put([(4, 1), (12, 1)], core[3])
        p.set(8, 3, core[2]); p.set(12, 8, core[2])
        recolor_cells(p, cells_handle(kind), 'netherite' if name == 'star' else 'deepslate')
        recolor_cells(p, cells_knot(kind), 'gold'); p.set(10, 6, core[2])
        recolor_cells(p, cells_pommel(kind), 'gold'); p.set(3, 13, core[2])
        if name == 'worldheart':
            p.put([(6, 1), (10, 1)], c[1]); p.put([(5, 0), (11, 0)], s[2])
    elif name == 'feather':
        f = R('feather'); p.set(9, 2, f[3]); p.set(8, 3, f[2])
    elif name == 'snow':
        p.set(9, 2, (240, 248, 255, 255)); p.set(8, 3, (210, 230, 245, 255))
    elif name == 'poplar':
        p.set(9, 2, R('leaves_green')[3]); p.set(8, 3, R('candle')[2]); p.set(10, 3, R('apple')[2])
    elif name == 'apple':
        a = R('apple'); p.set(9, 3, a[2]); p.set(9, 2, a[3]); p.set(10, 2, R('leaves_green')[2])
    elif name == 'leaf':
        l = R('leaves_green'); p.set(10, 2, l[2]); p.set(11, 3, l[1]); p.set(5, 10, l[2])
    elif name == 'timberfall':
        heavy_head(p, kind, head); double_bit(p, head)
        p.put([(11, 6)], g[2]); p.put([(8, 2)], R('netherite')[3])
        recolor_cells(p, cells_handle(kind), 'dark_oak_log'); recolor_cells(p, cells_knot(kind), 'gold')
        p.set(9, 7, R('emerald')[2]); recolor_cells(p, cells_pommel(kind), 'gold'); p.set(3, 13, R('emerald')[2])
        finial(p, kind)
    elif name in ('fang', 'worldfeller'):
        f = R('fang')
        # jagged fang edge: notch pixels on the cutting edge
        out = darken(f[0], 0.5)
        p.set(7, 3, f[3]); p.set(6, 4, out); p.set(6, 5, f[2]); p.set(5, 5, out); p.set(6, 6, out); p.set(5, 6, f[3]); p.set(4, 6, out)
        p.set(7, 2, out); p.set(8, 2, f[3])
        recolor_cells(p, cells_handle(kind), 'dark_handle'); recolor_cells(p, cells_knot(kind), 'netherite')
        p.set(9, 7, R('amethyst')[2]); recolor_cells(p, cells_pommel(kind), 'netherite'); p.set(3, 13, R('amethyst')[2])
        if name == 'worldfeller':
            heavy_head(p, kind, 'fang'); double_bit(p, 'netherite')
            recolor_cells(p, cells_handle(kind), 'dark_oak_log'); recolor_cells(p, cells_knot(kind), 'gold')
            finial(p, kind); p.set(13, 6, R('amethyst')[2])
    elif name in ('creaking', 'grovewarden'):
        e = R('creaking_eye')
        p.set(8, 3, e[2]); p.set(10, 4, e[2])
        recolor_cells(p, cells_handle(kind), 'dark_oak_log'); recolor_cells(p, cells_knot(kind), 'dark_oak_log')
        recolor_cells(p, cells_pommel(kind), 'pale_moss')
        p.set(7, 10, R('pale_moss')[3]); p.set(5, 11, R('pale_moss')[2])
        if name == 'grovewarden':
            heavy_head(p, kind, 'pale_oak'); double_bit(p, 'pale_oak')
            p.set(13, 6, e[2]); roots(p); finial(p, kind)
            recolor_cells(p, cells_knot(kind), 'gold'); p.set(9, 7, e[2])
    elif name == 'roots':
        roots(p)
        recolor_cells(p, cells_handle(kind), 'mangrove'); recolor_cells(p, cells_knot(kind), 'moss')
        recolor_cells(p, cells_pommel(kind), 'mangrove'); p.set(3, 13, R('leaves_green')[2])
        heavy_head(p, kind, 'mangrove')


# --- shovel post effects ------------------------------------------------------
BLADE_REGION = [(x, y) for y in range(0, 11) for x in range(6, 16) if (x, y) not in set(SHOVEL_HANDLE)]


def retint(p: Pix, cells, mat):
    """Recolour blade pixels onto another ramp, keeping their shade (index in the iron ramp the template was mapped to)."""
    iron = [tuple(c[:3]) for c in R('iron')]
    r = R(mat)
    for x, y in cells:
        c = p.get(x, y)
        if c[3] and tuple(c[:3]) in iron:
            p.set(x, y, r[iron.index(tuple(c[:3]))])
    return p


def auto_outline(p: Pix, body, edge_light, edge_dark=None):
    """1px outline around a drawn blade: top / left neighbours in edge_light, bottom / right in edge_dark."""
    edge_dark = edge_dark or OUTLINE
    if isinstance(edge_dark, str):
        edge_dark = hx(edge_dark)
    body = set(body)
    hand = set(SHOVEL_HANDLE)
    for x, y in body:
        for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)):
            q = (x + dx, y + dy)
            if q in body or q in hand or not (0 <= q[0] < 16 and 0 <= q[1] < 16):
                continue
            p.set(*q, edge_light if dx < 0 or dy < 0 else edge_dark)
    return p


def diamond(cx, cy, r):
    return [(cx + dx, cy + dy) for dy in range(-r, r + 1) for dx in range(-r, r + 1) if abs(dx) + abs(dy) <= r]


def post_shovel(p: Pix, name, head):
    g = R('gold')
    if name == 'bone':  # Prospector's: bone grip and bone pommel on the iron blade
        recolor_cells(p, cells_grip('shovel'), 'bone_item', flat=True)
        recolor_cells(p, cells_pommel('shovel'), 'bone_item', flat=True)
        p.set(12, 4, R('bone_item')[2]); p.set(11, 5, R('bone_item')[1])
    elif name == 'beach':  # sand blade, prismarine rim, shell gem on the knot
        pr, sh = R('prismarine'), R('shell')
        p.set(9, 7, sh[3]); p.set(8, 7, sh[1])
        p.put([(13, 4), (13, 5), (12, 6)], pr[1]); p.set(11, 7, pr[0]); p.set(13, 3, pr[2])
    elif name == 'sieve':  # Panner's: holes in the blade (sieve) and gold flecks
        holes = darken(R('iron')[0], 0.55)
        p.put([(11, 4), (13, 4), (12, 5), (10, 5), (11, 6)], holes)
        p.put([(12, 3), (13, 5), (10, 4)], R('raw_gold')[3]); p.set(12, 6, R('raw_gold')[2])
    elif name == 'sirocco':  # breeze streaks across the sand blade
        b = R('breeze')
        p.put([(13, 4), (12, 4), (11, 4)], b[3]); p.put([(12, 5), (11, 5)], b[2]); p.set(10, 5, b[1]); p.set(13, 3, b[2])
    elif name == 'fulgurite':  # fork-lightning crack through the glassy blade
        f = R('star')
        p.put([(13, 3), (12, 4), (12, 5), (11, 6)], f[3]); p.put([(13, 5), (13, 4)], f[2]); p.set(10, 5, f[1])
    elif name == 'dowser':  # echo glow on the tip
        e = R('echo')
        p.put([(13, 3), (14, 4)], e[3]); p.put([(12, 3), (13, 4)], e[2]); p.set(14, 3, e[3])
    elif name == 'soul':  # two soul-flame pixels on the blade and a small blue flame above it
        s = R('soul')
        p.put([(12, 4), (11, 5)], s[2]); p.set(12, 5, s[3])
        p.set(13, 1, s[2]); p.set(13, 0, s[3]); p.set(12, 2, s[1])
    elif name == 'eldorado':  # gold nuggets studding the blade
        n = R('raw_gold')
        p.put([(12, 4), (11, 6), (13, 5), (10, 4)], n[3]); p.put([(11, 3), (12, 6), (9, 5)], n[2])
    elif name == 'excavator':  # wide square head: a literal 3x3 of studs, iron frame, redstone band on the lower edge
        i_, rs = R('iron'), R('redstone')
        p.clear(BLADE_REGION)
        body = [(x, y) for x in range(9, 16) for y in range(0, 7) if (x, y) not in set(SHOVEL_HANDLE)]
        for x, y in body:
            if x in (9, 15) or y in (0, 6):  # frame
                p.set(x, y, i_[1] if (x + y) % 2 else i_[2])
            elif (x - 10) % 2 == 0 and (y - 1) % 2 == 0:  # stud
                p.set(x, y, i_[3])
            else:  # groove
                p.set(x, y, i_[0])
        p.set(12, 3, rs[3]); p.put([(11, 3), (13, 3), (12, 2), (12, 4)], rs[1])
        p.put([(10, 6), (11, 6), (12, 6), (13, 6), (14, 6), (15, 6), (15, 5), (15, 4)], rs[2])
        auto_outline(p, body, darken(i_[0], 0.45))
    elif name == 'gaia':  # four regions, one per piece it is built from, emerald finial
        cells = SHOVEL_INSIDE + [(14, 3), (14, 4), (14, 5), (13, 6), (12, 7), (11, 8)]
        retint(p, [c for c in cells if c[0] <= 11 and c[1] <= 4], 'sand')
        retint(p, [c for c in cells if c[0] >= 12 and c[1] <= 4], 'amber')
        retint(p, [c for c in cells if c[0] >= 12 and c[1] >= 5], 'packed_ice')
        retint(p, [c for c in cells if c[0] <= 11 and c[1] >= 5], 'soul_sand')
        s = R('soul')
        p.put([(10, 5), (11, 6)], s[2]); p.set(11, 7, s[3])
        e = R('emerald')
        p.set(12, 1, e[1]); p.set(13, 1, e[2]); p.set(13, 0, e[3]); p.set(14, 1, e[1])
    elif name == 'sandworm':  # a fat segmented worm along the handle, ringed with dark grooves, open tunnel mouth at the tip
        s = R('sand'); k = hx('0e0b06')
        p.clear(BLADE_REGION)
        body = {}
        for x in range(7, 16):
            for y in range(0, 9):
                a, b = x - y, x + y  # a runs along the blade, b across it
                if not (13 <= b <= 17 and 4 <= a <= 13) or (x, y) in set(SHOVEL_HANDLE):
                    continue
                c = s[3] if b <= 14 else s[2] if b <= 15 else s[1] if b <= 16 else s[0]
                if a in (7, 8) or a in (10, 11):  # segment grooves
                    c = darken(s[0], 0.7)
                body[(x, y)] = c
        for q in [(15, 0), (14, 0), (13, 1)]:  # tunnel mouth: dark hole ringed with teeth
            body[q] = k
        for q in [(15, 1), (14, 1), (13, 0), (12, 2), (15, 2)]:
            body[q] = s[3]
        for q, c in body.items():
            p.set(*q, c)
        auto_outline(p, body, darken(s[0], 0.45))
    elif name == 'tidecarver':  # prismarine blade with a nautilus-spiral hook around a heart-of-the-sea gem
        pr, sl, ht = R('prismarine'), R('sea_lantern'), R('heart')
        p.clear(BLADE_REGION)
        body = diamond(11, 4, 3)
        ring = {(dx, dy) for dx in range(-2, 3) for dy in range(-2, 3) if abs(dx) + abs(dy) == 2} - {(1, 1)} | {(2, 1), (1, 2)}
        for x, y in body:
            dx, dy = x - 11, y - 4
            c = pr[3] if dx + dy < -1 else pr[2] if dx + dy < 1 else pr[1] if dx + dy < 3 else pr[0]
            if (dx, dy) in ring:
                c = sl[3] if dx + dy <= 0 else sl[2]
            p.set(x, y, c)
        p.set(11, 4, ht[3]); p.put([(12, 4), (11, 5)], ht[2])
        auto_outline(p, body, darken(pr[0], 0.45))
    elif name == 'rift':  # dark cracked earth with a glowing seam through it; sand and sea at its two ends (both Relics fused)
        d, fl = R('deepslate'), R('flame')
        p.clear(BLADE_REGION)
        body = diamond(11, 4, 3)
        for x, y in body:
            dx, dy = x - 11, y - 4
            p.set(x, y, d[2] if dx + dy < -1 else d[1] if dx + dy < 2 else d[0])
        for q in [(13, 3), (12, 3), (12, 4), (11, 4), (11, 5), (10, 5), (10, 6)]:  # the seam
            p.set(*q, fl[3] if q in ((12, 4), (11, 4)) else fl[2])
        p.put([(14, 4), (12, 5), (11, 6), (13, 4), (10, 4)], R('magma')[1])  # cracks branching off it
        p.set(13, 2, R('sand')[3]); p.set(9, 5, R('prismarine')[3])
        auto_outline(p, body, darken(d[0], 0.45))


def roots(p):
    rt = R('dark_oak_log'); l = R('leaves_green')
    p.set(6, 7, rt[1]); p.set(6, 8, rt[0]); p.set(5, 9, rt[1])
    p.set(11, 9, rt[1]); p.set(12, 9, rt[0]); p.set(12, 10, rt[1])
    p.set(13, 5, l[2]); p.set(14, 6, l[1])


def build(kind, spec):
    file, disp, rarity, head, o = spec
    p = base(kind, head)
    if rarity == 'relic':
        p = apply_rarity(p, kind, 'epic', head, handle=o.get('handle'), gem=o.get('gem', 'diamond'), band=o.get('band'))
        if kind == 'shovel':
            post_shovel(p, o['post'], head)
        else:
            post(p, kind, o['post'], head)
    else:
        p = apply_rarity(p, kind, rarity, head, knot=o.get('knot'), handle=o.get('handle'), gem=o.get('gem', 'diamond'),
                         band=o.get('band'), edge=o.get('edge'), pommel_gem=o.get('pommel_gem', 'diamond'))
        if o.get('post'):
            if kind == 'shovel':
                post_shovel(p, o['post'], head)
            else:
                post(p, kind, o['post'], head)
    if o.get('wax'):
        honeycomb(p, kind)
    return p


def render(outdir):
    res = {}
    for kind, specs in (('pickaxe', PICKAXES), ('axe', AXES), ('shovel', SHOVELS)):
        for spec in specs:
            p = build(kind, spec)
            p.save(os.path.join(outdir, 'items', spec[0] + '.png'))
            res[spec[0]] = (p, spec)
    return res


if __name__ == '__main__':
    render(OUT)

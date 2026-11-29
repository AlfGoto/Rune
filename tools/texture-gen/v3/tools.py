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
    # Farming (docs/jobs/farming.md): an axe that only veins pumpkins and melons
    ('gourd_cleaver', 'Gourd Cleaver', 'rare', 'pumpkin', {'gem': 'melon_flesh', 'post': 'gourd'}),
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
# Hoes (Farming, docs/jobs/farming.md): vanilla iron_hoe template. Upgrade lines:
#   SPEED stone_hoe > copper_hoe > reapers_hoe > scythe     YIELD flint_hoe > farmers_hoe > cornucopia_hoe > horn_of_plenty
#   LANDS jungle + desert + nether + ocean + mushroom > demeters_hoe     RELICS harvest_moon, verdant_heart > eden
HOES = [
    ('flint_hoe', 'Flint Hoe', 'common', 'flint', {'knot': 'string'}),
    ('stone_hoe', 'Stone Hoe', 'common', 'cobble', {'knot': 'string'}),
    ('farmers_hoe', "Farmer's Hoe", 'uncommon', 'iron', {'post': 'wheat_ear'}),
    ('jungle_hoe', 'Jungle Hoe', 'rare', 'leaves_green', {'handle': 'bamboo_stalk', 'gem': 'cocoa', 'post': 'cocoa'}),
    ('reapers_hoe', "Reaper's Hoe", 'rare', 'iron', {'handle': 'breeze', 'gem': 'amber', 'post': 'sickle'}),
    ('cornucopia_hoe', 'Cornucopia Hoe', 'rare', 'iron', {'gem': 'emerald', 'post': 'gourds'}),
    ('ocean_hoe', 'Ocean Hoe', 'rare', 'prismarine', {'handle': 'kelp', 'gem': 'sea_lantern'}),
    ('desert_hoe', 'Desert Hoe', 'rare', 'sand', {'handle': 'cactus', 'gem': 'amber', 'post': 'spines'}),
    ('nether_hoe', 'Nether Hoe', 'rare', 'nether_wart', {'handle': 'crimson', 'gem': 'magma'}),
    ('mushroom_hoe', 'Mushroom Hoe', 'epic', 'mushroom_red', {'band': 'mushroom_brown', 'gem': 'glow', 'post': 'spots'}),
    ('scythe', 'Scythe', 'epic', 'iron', {'band': 'netherite', 'gem': 'amber', 'post': 'scythe'}),
    ('horn_of_plenty', 'Horn of Plenty', 'legendary', 'gold', {'gem': 'emerald', 'pommel_gem': 'apple', 'post': 'horn'}),
    ('demeters_hoe', "Demeter's Hoe", 'legendary', 'gold', {'band': 'wheat', 'gem': 'mushroom_red', 'pommel_gem': 'emerald', 'post': 'demeter'}),
    ('harvest_moon', 'Harvest Moon', 'relic', 'moon', {'post': 'moon'}),
    ('verdant_heart', 'Verdant Heart', 'relic', 'leaves_green', {'post': 'verdant'}),
    ('eden', 'Eden', 'relic', 'moon', {'post': 'eden'}),
]
for mat, pre in COPPER:
    HOES.insert(3, (f'{pre}copper_hoe', f'{pre.replace("_", " ").title()}Copper Hoe', 'uncommon', mat, {}))
    HOES.insert(4, (f'waxed_{pre}copper_hoe', f'Waxed {pre.replace("_", " ").title()}Copper Hoe', 'uncommon', mat, {'wax': True}))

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


# --- hoe post effects ---------------------------------------------------------
HOE_BLADE = [(x, y) for y in range(0, 5) for x in range(0, 12)]  # the blade area, left of the collar


def outline(p: Pix, body, light, dark=None, avoid=()):
    """1px outline around drawn cells: top / left neighbours in light, bottom / right in dark."""
    dark = hx(dark or OUTLINE) if isinstance(dark or OUTLINE, str) else dark
    body, avoid = set(body), set(avoid)
    for x, y in body:
        for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)):
            q = (x + dx, y + dy)
            if q in body or q in avoid or not (0 <= q[0] < 16 and 0 <= q[1] < 16) or p.get(*q)[3]:
                continue
            p.set(*q, light if dx < 0 or dy < 0 else dark)
    return p


def paint(p: Pix, rows, key, dx=0, dy=0):
    """ASCII rows -> cells; returns the drawn cells (for outline)."""
    cells = []
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                p.set(x + dx, y + dy, key[ch])
                cells.append((x + dx, y + dy))
    return cells


def crescent(p: Pix, mat, dx=1, dy=0):
    """Crescent-moon blade: a C opening toward the handle, thick on the left, thin horns. Lit on its outer rim."""
    r = R(mat)
    return paint(p, ['...HHHX..', '.HHXX..XD', 'HHX......', 'HX.......', 'HX.......', 'XXD......', '.XDD.....', '...DD....'],
                 {'H': r[3], 'X': r[2], 'D': r[1]}, dx, dy)


def heart_pommel(p: Pix, mat):
    h = R(mat)
    cells = paint(p, ['HX.XD', 'HXXXD', '.XXD.', '..D..'], {'H': h[3], 'X': h[2], 'D': h[1]}, 0, 12)
    outline(p, cells, darken(h[0], 0.45))
    return cells


def post_hoe(p: Pix, name, head):
    hand = cells_handle('hoe')
    if name == 'wheat_ear':  # Farmer's: a wheat ear tied under the collar with string
        w = R('wheat')
        p.set(13, 6, R('string')[1]); p.put([(14, 7), (13, 8)], w[3]); p.put([(13, 7), (14, 8)], w[2]); p.set(13, 9, w[1])
    elif name == 'cocoa':  # a cocoa pod hanging from the collar
        c = R('cocoa'); p.set(13, 6, R('leaves_green')[1]); p.put([(13, 7), (14, 7)], c[3]); p.put([(13, 8), (14, 8)], c[2])
    elif name == 'spines':  # cactus spines on the sand blade
        p.put([(8, 1), (10, 2)], R('cactus')[3]); p.set(7, 3, R('cactus')[1])
    elif name == 'gourds':  # a small pumpkin and a melon slice hang from the knot
        pu, me, fl = R('pumpkin'), R('melon'), R('melon_flesh')
        p.set(13, 6, R('leaves_green')[1])
        p.put([(13, 7)], pu[3]); p.put([(14, 7), (13, 8)], pu[2]); p.set(14, 8, pu[1])
        p.put([(12, 9)], fl[3]); p.set(13, 9, fl[2]); p.put([(12, 10), (13, 10)], me[2]); p.set(11, 9, fl[1])
    elif name == 'spots':  # white mushroom spots on the red cap
        sp = hx('f0e8e0'); p.put([(7, 1), (9, 2), (10, 4)], sp)
    elif name == 'sickle':  # Reaper's: a long blade curving down into a hook on the left
        i_ = R('iron'); p.clear([c for c in HOE_BLADE if c not in hand])
        cells = paint(p, ['...XXXX.', '.XHHHHXX', 'XHD.....', 'HD......', 'XD......', 'D.......'],
                      {'H': i_[3], 'X': i_[2], 'D': i_[1]}, 3, 0)
        outline(p, cells, darken(i_[0], 0.45), avoid=hand)
    elif name == 'scythe':  # a long single-bit blade sweeping over the whole top, netherite back
        i_, n = R('iron'), R('netherite'); p.clear([c for c in HOE_BLADE if c not in hand])
        cells = paint(p, ['.....nnnnnn.', '..nnnXXXXXXn', 'nXXHHHHHHHHX', '..DDDDDDDXXX'],
                      {'n': n[2], 'H': i_[3], 'X': i_[2], 'D': i_[1]}, 0, 0)
        outline(p, cells, darken(n[0], 0.45), avoid=hand)
    elif name == 'horn':  # a golden horn on the collar, its mouth on the left spilling crops
        g = R('gold'); p.clear([c for c in HOE_BLADE if c not in hand])
        k = darken(g[0], 0.5)
        cells = paint(p, ['.HXXr.....', 'HkkXrXD...', 'HkkXrXXrD.', 'HkXXrXDrDD', '.XXDr.....'],
                      {'H': g[3], 'X': g[2], 'D': g[1], 'r': g[0], 'k': k}, 2, 0)
        outline(p, cells, darken(g[0], 0.45), avoid=hand)
        spray = {(1, 0): R('wheat')[3], (2, 0): R('wheat')[2], (1, 1): R('carrot')[2], (0, 2): R('apple')[2],
                 (1, 3): R('melon_flesh')[2], (0, 1): R('leaves_green')[2], (1, 4): R('carrot')[3], (0, 4): R('wheat')[2]}
        for q, c in spray.items():
            p.set(*q, c)
    elif name == 'demeter':  # five gem inlays, one per Lands hoe it is built from
        for q, m in [((7, 1), 'leaves_green'), ((9, 1), 'amber'), ((10, 3), 'sea_lantern'), ((11, 5), 'nether_wart')]:
            p.set(*q, R(m)[3])
    elif name in ('moon', 'eden'):  # crescent-moon blade; Eden: leaf tips + Verdant Heart's heart pommel
        p.clear([c for c in HOE_BLADE if c not in hand])
        cells = crescent(p, 'moon')
        outline(p, cells, darken(R('moon')[0], 0.45), avoid=hand)
        recolor_cells(p, hand, 'oak_log')
        recolor_cells(p, cells_knot('hoe'), 'gold')
        w = R('wheat')
        if name == 'moon':  # wheat-sheaf pommel
            recolor_cells(p, cells_pommel('hoe'), 'wheat')
            p.put([(1, 13), (2, 15)], w[3]); p.put([(1, 14), (1, 12)], w[2])
        else:
            l, gl = R('leaves_green'), R('glow')
            p.put([(3, 6), (10, 6)], gl[3]); p.put([(2, 5), (11, 7)], l[2])
            recolor_cells(p, hand, 'dark_oak_log'); recolor_cells(p, cells_knot('hoe'), 'gold')
            p.set(10, 6, R('emerald')[3])
            heart_pommel(p, 'leaves_green')
            p.put([(7, 9), (5, 11)], l[2]); p.set(9, 7, l[1])
            finial(p, 'hoe')
    elif name == 'verdant':  # a sprout for a head and a vine-wrapped green heart for a pommel
        l, o = R('leaves_green'), R('oak_log'); p.clear([c for c in HOE_BLADE if c not in hand])
        cells = paint(p, ['..HXX.....', '.HXXXD..h.', '..XDD.hxd.', '....d.xd..', '.....d....'],
                      {'H': l[3], 'X': l[2], 'D': l[1], 'h': l[3], 'x': l[2], 'd': o[1]}, 2, 0)
        outline(p, cells, darken(l[0], 0.45), avoid=hand)
        recolor_cells(p, hand, 'oak_log'); recolor_cells(p, cells_knot('hoe'), 'moss')
        heart_pommel(p, 'leaves_green')
        p.put([(7, 9), (5, 11), (9, 7)], l[2]); p.put([(8, 8), (6, 10)], l[1])


def post_gourd(p: Pix):
    """Gourd Cleaver: a broad square cleaver blade, pumpkin on top (ribs), melon rind below (stripes), a seed notch."""
    pu, me = R('pumpkin'), R('melon')
    p.clear([(x, y) for y in range(0, 9) for x in range(3, 14) if (x, y) not in set(cells_handle('axe'))])
    cells = paint(p, ['.PPpPPq', 'PPPpPPq', 'PPPpPpq', 'MMnMMn.', 'MnMMnm.', '.ms.m..'],
                  {'P': pu[3], 'p': pu[2], 'q': pu[1], 'M': me[3], 'm': me[2], 'n': me[1], 's': hx('1a1208')}, 5, 1)
    outline(p, cells, darken(pu[0], 0.45), avoid=cells_handle('axe'))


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
        elif kind == 'hoe':
            post_hoe(p, o['post'], head)
        else:
            post(p, kind, o['post'], head)
    else:
        p = apply_rarity(p, kind, rarity, head, knot=o.get('knot'), handle=o.get('handle'), gem=o.get('gem', 'diamond'),
                         band=o.get('band'), edge=o.get('edge'), pommel_gem=o.get('pommel_gem', 'diamond'))
        if o.get('post'):
            if kind == 'shovel':
                post_shovel(p, o['post'], head)
            elif kind == 'hoe':
                post_hoe(p, o['post'], head)
            elif o['post'] == 'gourd':
                post_gourd(p)
            else:
                post(p, kind, o['post'], head)
    if o.get('wax'):
        honeycomb(p, kind)
    return p


def render(outdir):
    res = {}
    for kind, specs in (('pickaxe', PICKAXES), ('axe', AXES), ('shovel', SHOVELS), ('hoe', HOES)):
        for spec in specs:
            p = build(kind, spec)
            p.save(os.path.join(outdir, 'items', spec[0] + '.png'))
            res[spec[0]] = (p, spec)
    return res


if __name__ == '__main__':
    render(OUT)

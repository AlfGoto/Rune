"""Material ramps, each sampled from a vanilla 26.1 texture: [dark, mid, light, highlight]."""
from pix import block, item, ramp_from, hx

_cache = {}


def R(name):
    return _cache[name]


def _b(name, src, **kw):
    _cache[name] = ramp_from(block(src), 4, **kw)


def _i(name, src, **kw):
    _cache[name] = ramp_from(item(src), 4, **kw)


def _lit(name, *hexes):
    _cache[name] = [hx(h) for h in hexes]


# -- stone & metal ------------------------------------------------------------
_i('flint', 'flint', lo=0.05, hi=0.85)
_i('coal', 'coal', lo=0.05, hi=0.8)
_b('stone', 'stone', lo=0.1, hi=0.95)
_b('cobble', 'cobblestone', lo=0.1, hi=0.95)
_b('copper', 'copper_block', lo=0.1, hi=0.98)
_b('copper_exposed', 'exposed_copper', lo=0.1, hi=0.98)
_b('copper_weathered', 'weathered_copper', lo=0.1, hi=0.98)
_b('copper_oxidized', 'oxidized_copper', lo=0.1, hi=0.98)
_lit('iron', '6b6b6b', 'c1c1c1', 'd8d8d8', 'ffffff')  # vanilla iron tool ramp
_b('gold', 'gold_block', lo=0.12, hi=0.98)
_i('diamond', 'diamond', lo=0.1, hi=0.98)
_b('netherite', 'netherite_block', lo=0.05, hi=0.95)
_b('obsidian', 'obsidian', lo=0.0, hi=0.98, skip_dark=0.0)
_b('crying', 'crying_obsidian', lo=0.2, hi=0.98, skip_dark=0.05)
_b('amethyst', 'amethyst_block', lo=0.1, hi=0.98)
_b('prismarine', 'prismarine', lo=0.1, hi=0.98)
_b('sculk', 'sculk', lo=0.1, hi=0.98, skip_dark=0.03)
_i('echo', 'echo_shard', lo=0.1, hi=0.98)
_i('emerald', 'emerald', lo=0.1, hi=0.98)
_b('redstone', 'redstone_block', lo=0.1, hi=0.98)
_b('bone', 'bone_block_side', lo=0.1, hi=0.98)
_b('raw_iron', 'raw_iron_block', lo=0.1, hi=0.98)
_b('magma', 'magma', lo=0.15, hi=0.98)
_i('blaze', 'blaze_rod', lo=0.1, hi=0.98)
_i('breeze', 'breeze_rod', lo=0.1, hi=0.98)
_b('moss', 'moss_block', lo=0.1, hi=0.98)
_b('lichen', 'glow_lichen', lo=0.3, hi=0.98, skip_dark=0.0)
_b('deepslate', 'deepslate', lo=0.05, hi=0.95)
_i('ender', 'ender_pearl', lo=0.1, hi=0.98)
_b('purpur', 'purpur_block', lo=0.1, hi=0.98)
_b('end_stone', 'end_stone', lo=0.1, hi=0.98)
_b('resin', 'resin_block', lo=0.1, hi=0.98)
_b('sea_lantern', 'sea_lantern', lo=0.2, hi=0.98)
_b('honey', 'honeycomb_block', lo=0.1, hi=0.98)
_b('chain', 'iron_bars', lo=0.1, hi=0.9) if False else _lit('chain', '3a3a3a', '6e6e6e', '9a9a9a', 'c8c8c8')
# -- woods --------------------------------------------------------------------
for w in ['oak', 'birch', 'spruce', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'pale_oak', 'crimson', 'warped', 'bamboo']:
    _b(w, f'{w}_planks', lo=0.1, hi=0.98)
_lit('poplar', '8a8f5c', 'c2c68e', 'dcdfa8', 'f0f1c9')  # no poplar texture in 26.1 (invented)
_b('oak_log', 'oak_log', lo=0.1, hi=0.95)
_b('dark_oak_log', 'dark_oak_log', lo=0.05, hi=0.95)
_b('pale_moss', 'pale_moss_block', lo=0.1, hi=0.98)
_b('leaves', 'oak_leaves', lo=0.15, hi=0.95, skip_dark=0.0)
_lit('leaves_green', '2e5a1c', '4a8a2a', '62b03a', '8ad455')  # oak leaves are grey-tinted in vanilla
# -- soft materials -----------------------------------------------------------
_lit('leather', '4a2f17', '7a4c26', '9b6534', 'bf8552')  # vanilla leather item colours
_lit('string', '8f8f8f', 'd9d9d9', 'ededed', 'ffffff')
_b('wool', 'white_wool', lo=0.2, hi=0.98)
_i('feather', 'feather', lo=0.3, hi=0.98)
_lit('stick_dark', '281e0b', '493615', '684e1e', '896727')  # vanilla stick outline, dark, mid, light
_lit('dark_handle', '0e0b06', '1f1710', '352a19', '4e3f27')
_lit('pink_petals', 'a24d6f', 'd877a1', 'f0a0c6', 'ffd1e6')
_lit('apple', '7a1515', 'c22a2a', 'e83c3c', 'ff7b7b')
_lit('absorb', 'b07a00', 'e8b81a', 'ffd93a', 'fff29a')  # the yellow absorption heart
_lit('star', 'c7b25a', 'f2e38a', 'fff6c2', 'ffffff')
_lit('fang', '55524a', '9c988c', 'd6d2c4', 'f5f2ea')
_lit('creaking_eye', 'c43d00', 'ff6a00', 'ffa040', 'ffd27a')
_lit('glow', '6a7a1c', 'b8c83a', 'e0ec6a', 'f6ffa8')
_lit('soul', '1f5c63', '3ea0a8', '7fdbe0', 'c8f6f8')
_lit('candle', 'b08a2a', 'e6c04a', 'f7df85', 'ffe9a8')
_lit('flame', 'c24a10', 'f08020', 'ffc040', 'fff0a0')

# -- earth & Excavation (shovels, Finds, Trove armor) ---------------------------
_b('sand', 'sand', lo=0.0, hi=1.0, skip_dark=0.0)
_b('red_sand', 'red_sand', lo=0.0, hi=1.0, skip_dark=0.0)
_b('dirt', 'dirt', lo=0.0, hi=0.7, skip_dark=0.0)
_b('podzol', 'podzol_top', lo=0.0, hi=1.0, skip_dark=0.0)
_b('gravel', 'gravel', lo=0.0, hi=1.0, skip_dark=0.0)
_b('clay', 'clay', lo=0.0, hi=1.0, skip_dark=0.0)
_b('packed_ice', 'packed_ice', lo=0.0, hi=1.0, skip_dark=0.0)
_b('blue_ice', 'blue_ice', lo=0.0, hi=1.0, skip_dark=0.0)
_b('soul_sand', 'soul_sand', lo=0.0, hi=1.0, skip_dark=0.0)
_b('jungle_log', 'jungle_log', lo=0.0, hi=1.0, skip_dark=0.0)
_i('amber', 'resin_clump', lo=0.0, hi=1.0, skip_dark=0.0)
_i('raw_gold', 'raw_gold', lo=0.0, hi=1.0, skip_dark=0.0)
_i('shell', 'nautilus_shell', lo=0.0, hi=1.0, skip_dark=0.0)
_i('snowball', 'snowball', lo=0.0, hi=1.0, skip_dark=0.0)
_i('bone_item', 'bone', lo=0.0, hi=1.0, skip_dark=0.0)
_i('heart', 'heart_of_the_sea', lo=0.0, hi=1.0, skip_dark=0.0)
_i('quartz', 'quartz', lo=0.0, hi=1.0, skip_dark=0.0)

# -- crops & Farming (hoes, Farming armor, Specialist sockets) ------------------
# Hand-picked from the vanilla crop textures: their own pixels mix hues (a carrot has green leaves), so a
# luminance sample would mix them too.
_lit('wheat', '7a5e12', 'b08d1e', 'd6b43a', 'f0d870')  # hay bale / wheat ear gold
_lit('carrot', '8a3a00', 'c75b00', 'f08a1a', 'ffb24a')
_lit('potato', '6d4a1a', '9d772e', 'c8973a', 'e9ba62')
_lit('beetroot', '5a0f12', '8c1c22', 'b6343c', 'd86068')
_lit('pumpkin', '7e3d0e', 'a0560b', 'd07a14', 'eda238')
_lit('melon', '24501a', '34791e', '52a028', '7cc040')  # melon rind
_lit('melon_flesh', '8a1c10', 'bf3123', 'e0503a', 'f08a70')
_lit('berry', '5a0f10', '8c1814', 'c22a22', 'e85a4a')  # sweet berries
_lit('glow_berry', '9a5a10', 'd57219', 'f4a73a', 'f4d27e')
_lit('cocoa', '301a0a', '4c2b13', '704425', '946038')
_lit('cane', '2a4c0d', '3b6318', '60a028', '8ad048')  # sugar cane
_lit('cactus', '2b4a14', '3f6a1c', '5b8c2b', '7fae46')
_lit('bamboo_stalk', '3d5a1f', '568112', '78a030', 'a4c860')  # green bamboo ('bamboo' = bamboo planks)
_lit('kelp', '2c3c0c', '415011', '5c7a22', '7a9e3a')
_lit('nether_wart', '4e1116', '7a1c24', 'a62530', 'cc4450')
_lit('mushroom_red', '7a1414', 'a82220', 'ce2d2b', 'e85a50')
_lit('mushroom_brown', '5e4432', '806050', '977251', 'b89272')
_lit('moon', 'a89a5a', 'd8cc8a', 'efe6b4', 'fffbe6')  # Harvest Moon: pale gold


def shade(name, i):
    return R(name)[i]

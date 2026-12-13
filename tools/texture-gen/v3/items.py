"""Plain Rune items that are not tools, armor or Finds: one draw function per item id (minecraft:item/generated)."""
from pix import Pix, item, block, lighten
from palettes import R
from blocks import TUNGSTEN


def everflow_bucket():
    """Everflow Bucket (Farming, Epic): the vanilla water bucket with a pale blue-ice rim, brighter water and a glint.
    Epic fanciness = extra highlight pixels, no gold."""
    p = Pix(img=item('water_bucket'))
    ice = R('blue_ice')
    water = {'234fcc': '2f63e0', '2e58d3': '3f74ee', '345fda': '4a82f5', '446fe9': '5f97fb', '5a82f3': '86b6ff'}
    p.remap(water)
    p.remap({'787878': ice[2], '989898': ice[3]})  # the rim
    p.put([(3, 3), (12, 3)], ice[1])  # rim ends
    p.set(6, 4, (255, 255, 255, 255)); p.set(10, 3, lighten(ice[3], 0.5))  # glint on the water
    p.put([(4, 7), (5, 11)], (255, 255, 255, 255))  # extra highlights on the bucket
    return p


def raw_tungsten():
    """Raw tungsten (Mining): the vanilla raw iron shape in the tungsten steel-blue ramp."""
    return Pix(img=item('raw_iron')).tint_ranked(TUNGSTEN)


def tungsten_ingot():
    """Tungsten ingot: the vanilla iron ingot shape in the tungsten steel-blue ramp."""
    return Pix(img=item('iron_ingot')).tint_ranked(TUNGSTEN)


def tungsten_block():
    """Tungsten block (an item only, never placed): the vanilla iron block face in the tungsten ramp."""
    return Pix(img=block('iron_block')).tint_ranked(TUNGSTEN)


ITEMS = {
    'raw_tungsten': raw_tungsten,
    'tungsten_ingot': tungsten_ingot,
    'tungsten_block': tungsten_block,
    'everflow_bucket': everflow_bucket,
}

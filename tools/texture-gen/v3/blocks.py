"""Custom Block textures (ADR 0006): 16x16 block faces made from a vanilla block, recoloured.

Tungsten ore = vanilla deepslate iron ore with its warm iron spots turned into a cool steel-blue tungsten ramp
(dark gunmetal to a bright silver glint), so it reads as a heavy metal and never as iron."""
from pix import Pix, block, hx

# the 5 warm tones of the deepslate iron ore spots, darkest first (vanilla 26.1 sample)
IRON_SPOTS = [(119, 103, 79), (136, 116, 85), (175, 142, 119), (216, 175, 147), (226, 192, 170)]
TUNGSTEN = [hx('333d4f'), hx('4e5d76'), hx('8597b3'), hx('c2cfe2'), hx('f0f5fc')]


def tungsten_ore():
    p = Pix(img=block('deepslate_iron_ore'))
    return p.remap({src: dst for src, dst in zip(IRON_SPOTS, TUNGSTEN)})


# id -> draw(); each is exported as assets/rune/textures/block/<id>.png with a cube_all model
BLOCKS = {
    'tungsten_ore': tungsten_ore,
}

# Solid Custom Blocks are note blocks on a reserved note (20-24). Must match the notes in the Java content
# (CustomBlocksContentModule). The exporter writes minecraft:blockstates/note_block.json from this.
NOTES = {
    'tungsten_ore': 20,
}

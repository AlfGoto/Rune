"""Relic animations: a vertical strip of 16x16 frames per Relic (docs/art-direction.md, "Relic animations").

Frame 0 is exactly the still texture (`tools.build`), so the still look never changes. Every other frame edits
only a few motif pixels of that frame (dim, blend, or one drifting pixel): no new shapes, no glow, no
anti-aliasing. Export: `export_all.py` writes `<id>.png` as a strip next to a `<id>.png.mcmeta`.

To animate a new Relic: add one function `anim_<name>(frames)` and one line in `RELICS`.
"""
from pix import Pix
from palettes import R

FRAMES = 6      # strip height = 16 * FRAMES
FRAMETIME = 5   # ticks per frame: a slow loop of FRAMES * FRAMETIME = 30 ticks


# --- helpers ---------------------------------------------------------------------
def animate(still, edit, frames=FRAMES):
    """`frames` copies of `still` (frame 0 untouched); `edit(i, frame)` changes frame i (i >= 1) in place."""
    out = [still.copy() for _ in range(frames)]
    for i in range(1, frames):
        edit(i, out[i])
    return out


def dim(p: Pix, pts, f):
    """Scale the colour of the opaque pixels at `pts` by f (< 1 darkens). Alpha is kept."""
    for x, y in pts:
        c = p.get(x, y)
        if c[3]:
            p.set(x, y, (int(c[0] * f), int(c[1] * f), int(c[2] * f), c[3]))


def blend(p: Pix, pts, color, t):
    """Move the opaque pixels at `pts` a fraction t of the way to `color`."""
    for x, y in pts:
        c = p.get(x, y)
        if c[3]:
            p.set(x, y, tuple(int(c[k] + (color[k] - c[k]) * t) for k in range(3)) + (c[3],))


def drift(p: Pix, x, y, color):
    """One falling pixel, drawn only where the frame is still transparent (never over the head)."""
    if y is not None and not p.get(x, y)[3]:
        p.set(x, y, color)


# Brightness over the 6 frames: a slow heartbeat (1 = the still texture).
PULSE = [1.0, 0.8, 0.55, 0.4, 0.55, 0.8]
# Two quick beats then rest, for the Worldheart core.
BEAT = [1.0, 0.45, 1.0, 0.45, 0.8, 0.8]

ANTENNAE = [(6, 1), (10, 1), (5, 0), (11, 0)]
LEAF_PATH = [None, 2, 4, 6, 8, 10]  # y of the drifting leaf per frame (x = 13)
ROOTS = [(6, 7), (6, 8), (5, 9), (11, 9), (12, 9), (12, 10)]
EYES = [(8, 3), (10, 4)]
FANG_LIGHTS = [(7, 3), (5, 6), (6, 5)]


# --- one function per Relic --------------------------------------------------------
def anim_warden_pickaxe(still):
    return animate(still, lambda i, p: dim(p, ANTENNAE, PULSE[i]))


def anim_starbreaker(still):
    rays = [[(8, 0), (8, 1)], [(3, 3), (4, 3)], [(13, 12), (13, 13)], [(4, 1), (12, 1)], [(8, 3), (12, 8)]]
    return animate(still, lambda i, p: dim(p, rays[i - 1], 0.35))


def anim_worldheart(still):
    def edit(i, p):
        dim(p, [(8, 3), (10, 6), (12, 8)], BEAT[i])  # the core beats
        dim(p, ANTENNAE, PULSE[i])                    # the sculk pulses
    return animate(still, edit)


def anim_timberfall(still):
    leaf = R('leaves_green')[2]
    return animate(still, lambda i, p: drift(p, 13, LEAF_PATH[i], leaf))


def anim_evokers_hatchet(still):
    snap = [1.0, 1.0, 0.5, 0.5, 1.0, 1.0]  # edge closed, open, closed
    return animate(still, lambda i, p: dim(p, FANG_LIGHTS, snap[i]))


def anim_creaking_axe(still):
    blink = [1.0, 1.0, 1.0, 0.25, 0.25, 1.0]  # orange eyes on, off, on
    return animate(still, lambda i, p: dim(p, EYES, blink[i]))


def anim_motherroot(still):
    green = R('leaves_green')[3]
    left = [(6, 7), (6, 8), (5, 9)]      # the light runs down the left root, then the right one
    right = [(11, 9), (12, 9), (12, 10)]
    path = left + right

    def edit(i, p):
        blend(p, [path[i - 1]], green, 0.7)  # frame i lights root pixel i - 1 (frame 0 = still)
    return animate(still, edit)


def anim_worldfeller(still):
    snap = [1.0, 1.0, 0.5, 0.5, 1.0, 1.0]
    leaf = R('leaves_green')[2]

    def edit(i, p):
        dim(p, FANG_LIGHTS, snap[i])
        drift(p, 13, LEAF_PATH[i], leaf)
    return animate(still, edit)


def anim_grovewarden(still):
    blink = [1.0, 1.0, 1.0, 0.25, 0.25, 1.0]
    green = R('leaves_green')[3]
    glow = [0.0, 0.0, 0.3, 0.6, 0.3, 0.0]

    def edit(i, p):
        dim(p, EYES + [(13, 6), (9, 7)], blink[i])
        blend(p, ROOTS, green, glow[i])
    return animate(still, edit)


def anim_sandworm(still):
    sand = R('sand')[2]
    grain = [None, 8, 9, 10, 11, 12]   # a sand grain trickles down off the blade (x = 11)
    ripple = [[], [(9, 4)], [(10, 2), (8, 5)], [(9, 3)], [(10, 3), (8, 4)], [(9, 5)]]  # segments ripple

    def edit(i, p):
        dim(p, ripple[i], 0.7)
        drift(p, 11, grain[i], sand)
    return animate(still, edit)


def anim_tidecarver(still):
    crest = [(11, 1), (11, 2), (10, 3), (10, 4), (10, 5), (10, 6)]  # a wave crest rolls down the blade

    def edit(i, p):
        blend(p, [crest[i]], (235, 245, 255), 0.6)
    return animate(still, edit)


def anim_rift(still):
    purple = R('amethyst')[2]
    crack = [(12, 3), (13, 3), (11, 4), (12, 4), (10, 5), (11, 5), (9, 6), (10, 6), (8, 7), (9, 7), (10, 7)]
    open_ = [0.0, 0.3, 0.6, 0.8, 0.6, 0.3]   # the crack opens and closes, purple light inside

    def edit(i, p):
        blend(p, crack, purple, open_[i])
    return animate(still, edit)


def anim_harvest_moon(still):
    glint = [(5, 0), (4, 1), (3, 2), (3, 3), (3, 4)]   # a glint runs along the crescent
    sway = [1.0, 0.8, 0.6, 0.8, 1.0, 1.0]               # the wheat sheaf sways

    def edit(i, p):
        blend(p, [glint[i - 1]], (255, 255, 255), 0.7)
        dim(p, [(1, 12), (3, 13)], sway[i])
    return animate(still, edit)


def anim_verdant_heart(still):
    def edit(i, p):
        dim(p, [(4, 2), (5, 2), (6, 2), (7, 2), (8, 2)], BEAT[i])   # the heart beats
        dim(p, [(1, 11), (3, 11), (1, 12)], PULSE[i])               # the sprout sways
    return animate(still, edit)


def anim_eden(still):
    def edit(i, p):
        dim(p, [(6, 2), (7, 2), (8, 2), (9, 2)], BEAT[i])                   # the heart beats
        dim(p, [(13, 1), (12, 2), (13, 2), (12, 3), (13, 3)], PULSE[i])     # the leaf tips pulse
    return animate(still, edit)


# id -> animation. Ids are the Relic item ids (and texture names).
RELICS = {
    'warden_pickaxe': anim_warden_pickaxe,
    'starbreaker': anim_starbreaker,
    'worldheart': anim_worldheart,
    'timberfall': anim_timberfall,
    'evokers_hatchet': anim_evokers_hatchet,
    'creaking_axe': anim_creaking_axe,
    'motherroot': anim_motherroot,
    'worldfeller': anim_worldfeller,
    'grovewarden': anim_grovewarden,
    'sandworm': anim_sandworm,
    'tidecarver': anim_tidecarver,
    'rift': anim_rift,
    'harvest_moon': anim_harvest_moon,
    'verdant_heart': anim_verdant_heart,
    'eden': anim_eden,
}


def frames_for(item_id, still):
    """The animation frames of a Relic (frame 0 = `still`), or None when the item is not animated."""
    fn = RELICS.get(item_id)
    return fn(still) if fn else None

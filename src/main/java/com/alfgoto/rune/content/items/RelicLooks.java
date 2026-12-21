package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.items.RelicParticle;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;

/**
 * The particles each Relic shows around the player while held in the main hand (docs/art-direction.md,
 * "Relic animations"). A few particles per pulse (config {@code visuals.relic-particles}).
 * A new Relic adds one constant here and passes it to {@code ToolSpec#withParticles}.
 */
final class RelicLooks {

    /** A rare sculk charge pop (the Warden's heartbeat). */
    private static final RelicParticle SCULK_POP =
            RelicParticle.rare(Particle.SCULK_CHARGE, 3, 0.15).withData(0f);

    static final RelicParticle[] WARDEN_PICKAXE = {RelicParticle.of(Particle.SCULK_SOUL, 3), SCULK_POP};
    /** Dark smoke and a rare soul. */
    static final RelicParticle[] WITHER_BLADE = {
        RelicParticle.of(Particle.LARGE_SMOKE, 3), RelicParticle.rare(Particle.SOUL, 3, 0.3)
    };
    /** Both of its parents: dark smoke, a rare soul, and the sculk soul. */
    static final RelicParticle[] OBLIVION = {
        RelicParticle.of(Particle.LARGE_SMOKE, 2), RelicParticle.of(Particle.SCULK_SOUL, 2),
        RelicParticle.rare(Particle.SOUL, 3, 0.3)
    };
    /** The Warden Pickaxe's sculk soul and sculk pop. */
    static final RelicParticle[] WARDENS_FANG = WARDEN_PICKAXE;
    static final RelicParticle[] VERDANT_HEART = {RelicParticle.of(Particle.HAPPY_VILLAGER, 2)};
    /** Gold sparks (wax on). */
    static final RelicParticle[] HARVEST_MOON = {RelicParticle.of(Particle.WAX_ON, 3)};
    static final RelicParticle[] EDEN = {
        RelicParticle.of(Particle.HAPPY_VILLAGER, 3), RelicParticle.of(Particle.SPORE_BLOSSOM_AIR, 3)
    };
    static final RelicParticle[] STARBREAKER = {RelicParticle.of(Particle.END_ROD, 3)};
    static final RelicParticle[] WORLDHEART = {
        RelicParticle.of(Particle.SCULK_SOUL, 3), RelicParticle.of(Particle.END_ROD, 3)
    };
    /** Green falling leaves (the tinted leaves particle needs a colour). */
    private static final RelicParticle LEAVES =
            RelicParticle.of(Particle.TINTED_LEAVES, 3).withData(Color.fromRGB(0x5a9a32));

    static final RelicParticle[] TIMBERFALL = {LEAVES};
    static final RelicParticle[] EVOKERS_HATCHET = {RelicParticle.of(Particle.WITCH, 6)};
    static final RelicParticle[] CREAKING_AXE = {RelicParticle.of(Particle.PALE_OAK_LEAVES, 3)};
    static final RelicParticle[] MOTHERROOT = {
        RelicParticle.of(Particle.SPORE_BLOSSOM_AIR, 3), RelicParticle.rare(Particle.HAPPY_VILLAGER, 3, 0.4)
    };
    static final RelicParticle[] WORLDFELLER = {RelicParticle.of(Particle.WITCH, 6), LEAVES};
    static final RelicParticle[] GROVEWARDEN = {
        RelicParticle.of(Particle.PALE_OAK_LEAVES, 3), RelicParticle.of(Particle.SPORE_BLOSSOM_AIR, 3)
    };

    /** Sand grains falling (the falling dust particle needs a block; the Material is turned into block data when spawned). */
    private static final RelicParticle SAND_DUST =
            RelicParticle.of(Particle.FALLING_DUST, 3).withData(Material.SAND);

    /** Drips of water and a rare bubble. */
    static final RelicParticle[] TIDECARVER = {
        RelicParticle.of(Particle.DRIPPING_WATER, 3), RelicParticle.rare(Particle.BUBBLE_POP, 3, 0.3)
    };

    /** Sand grains trickling down. */
    static final RelicParticle[] SANDWORM = {SAND_DUST};

    /** Sand grains falling, and a rare orange spark of spice. */
    static final RelicParticle[] GOD_EMPEROR = {
        SAND_DUST, RelicParticle.rare(Particle.WAX_ON, 3, 0.3)
    };

    /** Purple light pulled into the crack, and sand falling out of it. */
    static final RelicParticle[] RIFT = {RelicParticle.of(Particle.REVERSE_PORTAL, 3), SAND_DUST};

    /** Embers rising and a rare drop of lava. */
    static final RelicParticle[] PHOENIX_BOW = {
        RelicParticle.of(Particle.SMALL_FLAME, 3), RelicParticle.rare(Particle.LAVA, 2, 0.3)
    };

    /** Soul fire sparks and a rare puff of smoke. */
    static final RelicParticle[] GHAST_WAND = {
        RelicParticle.of(Particle.SOUL_FIRE_FLAME, 3), RelicParticle.rare(Particle.LARGE_SMOKE, 2, 0.3)
    };

    /** Flames and a rare soul fire spark: the Phoenix Bow and the Ghast Wand together. */
    static final RelicParticle[] SUNFIRE = {
        RelicParticle.of(Particle.FLAME, 3), RelicParticle.rare(Particle.SOUL_FIRE_FLAME, 2, 0.3)
    };

    private RelicLooks() {}
}

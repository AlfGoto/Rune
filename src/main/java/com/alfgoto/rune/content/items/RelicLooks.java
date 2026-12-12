package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.items.RelicParticle;
import org.bukkit.Color;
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
    static final RelicParticle[] VERDANT_HEART = {RelicParticle.of(Particle.HAPPY_VILLAGER, 2)};
    static final RelicParticle[] HARVEST_MOON = {
        RelicParticle.of(Particle.END_ROD, 2), RelicParticle.of(Particle.HAPPY_VILLAGER, 1)
    };
    static final RelicParticle[] EDEN = {
        RelicParticle.of(Particle.END_ROD, 2), RelicParticle.of(Particle.HAPPY_VILLAGER, 3)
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

    /** Bubbles around the Tidecarver. */
    static final RelicParticle[] TIDECARVER = {RelicParticle.of(Particle.BUBBLE_POP, 3)};

    /** Pale ash dust drifting around the shovel. */
    static final RelicParticle[] SANDWORM = {RelicParticle.of(Particle.WHITE_ASH, 6)};

    /** Ash and bubbles: the Sandworm and the Tidecarver together. */
    static final RelicParticle[] RIFT = {
        RelicParticle.of(Particle.WHITE_ASH, 6), RelicParticle.of(Particle.BUBBLE_POP, 3)
    };

    private RelicLooks() {}
}

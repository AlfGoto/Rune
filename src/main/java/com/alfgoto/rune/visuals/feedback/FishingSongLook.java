package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * The songs of a fishing catch. <b>Every melody is here.</b>
 *
 * <p>Bite: one low "dong" for the fisher only, sent again and again while they can reel in. Catch: a suite of notes by
 * Rarity, heard by players near (Common = one ding, then longer and richer up to a small Legendary melody), with a
 * burst of particles in the Rarity colour at the bobber, bigger with the Rarity.
 */
@AutoService(EffectLook.class)
public final class FishingSongLook implements EffectLook {

    private static final float BITE_PITCH = 0.7f;

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        Map<String, Consumer<EffectUsedEvent>> presets = new HashMap<>();
        presets.put("fishing_bite", FishingSongLook::bite);
        for (Rarity rarity : Rarity.normal()) {
            presets.put("fishing_catch_" + rarity.id(), event -> caught(event, rarity));
        }
        return presets;
    }

    /**
     * The melody of a Rarity. Ticks (20 = 1 second) and note block clicks, in D major: D 8 and 20, F# 12 and 24,
     * A 15.
     */
    static NoteSuite melody(Rarity rarity) {
        return new NoteSuite(switch (rarity) {
            case COMMON -> List.of(bell(0, 20));
            case UNCOMMON -> List.of(bell(0, 12), bell(3, 15), bell(6, 20));
            case RARE -> List.of(bell(0, 8), bell(3, 12), bell(6, 15), bell(9, 20), bell(14, 24), chime(14, 12));
            case EPIC -> List.of(
                    chime(0, 8), chime(2, 12), chime(4, 15), chime(6, 20),
                    bell(10, 17), bell(12, 20), bell(16, 24),
                    bass(22, 8), bell(22, 20), chime(22, 12), chime(22, 15));
            case LEGENDARY -> List.of(
                    bass(0, 8), bell(0, 8), bell(3, 12), bell(6, 15), bass(9, 15), bell(9, 20),
                    bass(14, 13), bell(14, 17), bell(17, 20), bell(20, 24),
                    bass(26, 15), bell(26, 22), bell(29, 19), bell(32, 22), bell(36, 24),
                    bass(42, 8), bell(42, 20), bell(42, 24), chime(42, 12), chime(42, 15),
                    chime(46, 20), chime(50, 24));
            case CURSED -> throw new IllegalArgumentException("A catch is never Cursed");
        });
    }

    private static NoteSuite.Note bell(int tick, int click) {
        return new NoteSuite.Note(tick, Sound.BLOCK_NOTE_BLOCK_BELL, click, 1f);
    }

    private static NoteSuite.Note chime(int tick, int click) {
        return new NoteSuite.Note(tick, Sound.BLOCK_NOTE_BLOCK_CHIME, click, 0.7f);
    }

    private static NoteSuite.Note bass(int tick, int click) {
        return new NoteSuite.Note(tick, Sound.BLOCK_NOTE_BLOCK_BASS, click, 1f);
    }

    private static void bite(EffectUsedEvent event) {
        Player fisher = event.player();
        fisher.playSound(fisher.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, BITE_PITCH);
    }

    private static void caught(EffectUsedEvent event, Rarity rarity) {
        melody(rarity).play(event.player());
        burst(event.center().add(0, 0.5, 0), rarity);
    }

    private static void burst(Location at, Rarity rarity) {
        World world = at.getWorld();
        int step = rarity.ordinal();
        Particle.DustOptions dust =
                new Particle.DustOptions(Color.fromRGB(rarity.color().value()), 1f + 0.25f * step);
        double spread = 0.25 + 0.15 * step;
        world.spawnParticle(Particle.DUST, at, 12 + 15 * step, spread, spread, spread, 0, dust);
        if (rarity.compareTo(Rarity.RARE) >= 0) {
            double radius = 0.4 + 0.3 * step;
            int points = 12 * step;
            for (int i = 0; i < points; i++) {
                double angle = 2 * Math.PI * i / points;
                world.spawnParticle(Particle.DUST,
                        at.clone().add(Math.cos(angle) * radius, -0.3, Math.sin(angle) * radius), 1, 0, 0, 0, 0, dust);
            }
        }
        if (rarity.compareTo(Rarity.EPIC) >= 0) {
            world.spawnParticle(Particle.END_ROD, at, 10 * step, 0.2, 0.4, 0.2, 0.08);
        }
        if (rarity == Rarity.LEGENDARY) {
            world.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 60, 0.3, 0.5, 0.3, 0.4);
        }
    }
}

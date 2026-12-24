package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/**
 * Rune Bearers. {@code rune_bearer_warn}: a low growl the first time one targets a player. {@code rune_bearer_zap}:
 * an electric arc from the Bearer (the event center) to the player, with a crackle.
 */
@AutoService(EffectLook.class)
public final class RuneBearerLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("rune_bearer_warn", RuneBearerLook::warn, "rune_bearer_zap", RuneBearerLook::zap);
    }

    private static void warn(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().playSound(at, Sound.BLOCK_BEACON_AMBIENT, 1.5f, 0.5f);
        at.getWorld().playSound(at, Sound.ENTITY_ELDER_GUARDIAN_AMBIENT, 0.6f, 0.6f);
    }

    private static void zap(EffectUsedEvent event) {
        Location from = event.center();
        World world = from.getWorld();
        Location to = event.player().getLocation().add(0, 1, 0);
        if (to.getWorld() != world) {
            return;
        }
        var step = to.toVector().subtract(from.toVector());
        int points = (int) Math.max(4, step.length() * 4);
        step.multiply(1.0 / points);
        Location at = from.clone();
        for (int i = 0; i <= points; i++) {
            world.spawnParticle(Particle.ELECTRIC_SPARK, at, 1, 0.12, 0.12, 0.12, 0);
            at.add(step);
        }
        world.spawnParticle(Particle.ELECTRIC_SPARK, to, 12, 0.3, 0.4, 0.3, 0.2);
        world.playSound(to, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.5f, 1.4f);
    }
}

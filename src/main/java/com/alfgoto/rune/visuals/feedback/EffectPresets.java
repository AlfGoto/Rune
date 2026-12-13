package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/** One preset per effect id: a burst at the center, a ring, or both. One burst per use, never one per block. */
final class EffectPresets {

    private final Map<String, Consumer<EffectUsedEvent>> presets = new HashMap<>();

    EffectPresets() {
        presets.put("great_dig", EffectPresets::greatDig);
        presets.put("great_fell", EffectPresets::greatFell);
        presets.put("bloom", EffectPresets::bloom);
        presets.put("plow", EffectPresets::plow);
        presets.put("allay_miner", EffectPresets::allayMiner);
        presets.put("harvest_wave", event -> harvest(event, 0.8f, 12, 3, 3));
        presets.put("harvest_moon", event -> harvest(event, 0.6f, 16, event.radius() / 3.0, event.radius() / 3.0));
    }

    void play(EffectUsedEvent event) {
        Consumer<EffectUsedEvent> preset = presets.get(event.effectId());
        if (preset != null) {
            preset.accept(event);
        }
    }

    private static void greatDig(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_GRAVEL_BREAK, 2f, 0.6f);
        world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.6f, 1.4f);
        world.spawnParticle(Particle.BLOCK, at, 60, 1, 1, 1, 0, at.getBlock().getBlockData());
        world.spawnParticle(Particle.CLOUD, at, 20, 1, 1, 1, 0.05);
    }

    private static void greatFell(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_WITHER_BREAK_BLOCK, 1f, 0.7f);
        world.playSound(at, Sound.BLOCK_WOOD_BREAK, 2f, 0.6f);
        world.spawnParticle(Particle.SWEEP_ATTACK, at.clone().add(0, 1, 0), 12, 1.5, 0.5, 1.5, 0);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 1, 0), 40, 1.5, 1, 1.5, 0);
        double radius = event.radius();
        int points = (int) Math.max(16, radius * 6);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            Location ring = at.clone().add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius);
            world.spawnParticle(Particle.CLOUD, ring, 1, 0, 0.1, 0, 0.02);
        }
    }

    private static void allayMiner(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ALLAY_ITEM_GIVEN, 1f, 1.4f);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_BREAK, 1f, 0.8f);
        world.spawnParticle(Particle.ELECTRIC_SPARK, at, 20, 0.4, 0.4, 0.4, 0.1);
        for (var block : event.blocks()) {
            world.spawnParticle(Particle.CRIT, block.getLocation().add(0.5, 0.5, 0.5), 8, 0.3, 0.3, 0.3, 0.2);
        }
    }

    /** A dirt burst on every tilled block (capped), one hoe sound. */
    private static void plow(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ITEM_HOE_TILL, 1.5f, 0.8f);
        int shown = 0;
        for (var block : event.blocks()) {
            if (shown++ >= 40) {
                break;
            }
            world.spawnParticle(
                    Particle.BLOCK, block.getLocation().add(0.5, 1.05, 0.5), 6, 0.3, 0.1, 0.3, 0,
                    Material.DIRT.createBlockData());
        }
    }

    private static void bloom(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ITEM_BONE_MEAL_USE, 1f, 1f);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 1, 0), 30, 2, 0.5, 2, 0);
    }

    private static void harvest(EffectUsedEvent event, float pitch, int count, double spreadX, double spreadZ) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ITEM_CROP_PLANT, 1f, pitch);
        world.spawnParticle(Particle.SWEEP_ATTACK, at.clone().add(0, 0.5, 0), count, spreadX, 0.2, spreadZ, 0);
    }
}

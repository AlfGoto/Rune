package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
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
        presets.put("blast_mine", event -> blast(event, 20, 0.8f));
        presets.put("great_blast", event -> blast(event, 45, 0.5f));
        presets.put("ore_dash", event -> dash(event, Sound.BLOCK_AMETHYST_BLOCK_CHIME, Particle.CRIT));
        presets.put("dig_dash", event -> dash(event, Sound.BLOCK_GRAVEL_BREAK, Particle.CLOUD));
        presets.put("tree_dash", event -> dash(event, Sound.ENTITY_PLAYER_ATTACK_SWEEP, Particle.HAPPY_VILLAGER));
        presets.put("plow", EffectPresets::plow);
        presets.put("allay_miner", EffectPresets::allayMiner);
        presets.put("allay_guardian", EffectPresets::zap);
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

    /** Zap: a bright arc of sparks from the center (the Allay) to the hit mob, a crackle and a burst on it. */
    private static void zap(EffectUsedEvent event) {
        if (event.blocks().isEmpty()) {
            return;
        }
        Location from = event.center();
        World world = from.getWorld();
        Location to = event.blocks().get(0).getLocation().add(0.5, 1.0, 0.5);
        var step = to.toVector().subtract(from.toVector());
        int points = (int) Math.max(4, step.length() * 4);
        step.multiply(1.0 / points);
        Location at = from.clone();
        for (int i = 0; i <= points; i++) {
            world.spawnParticle(Particle.ELECTRIC_SPARK, at, 2, 0.08, 0.08, 0.08, 0);
            if (i % 3 == 0) {
                world.spawnParticle(Particle.END_ROD, at, 1, 0, 0, 0, 0);
            }
            at.add(step);
        }
        world.spawnParticle(Particle.ELECTRIC_SPARK, to, 25, 0.4, 0.5, 0.4, 0.3);
        world.spawnParticle(Particle.CRIT, to, 10, 0.3, 0.5, 0.3, 0.3);
        world.playSound(from, Sound.ENTITY_ALLAY_ITEM_GIVEN, 1f, 1.8f);
        world.playSound(to, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.4f, 2f);
    }

    /** Blast Mine / Great Blast: one explosion puff at the mined block. */
    private static void blast(EffectUsedEvent event, int count, float pitch) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, pitch + 0.6f);
        world.playSound(at, Sound.BLOCK_STONE_BREAK, 1.5f, pitch);
        world.spawnParticle(Particle.EXPLOSION, at, 1, 0, 0, 0, 0);
        double spread = event.radius() * 0.6;
        world.spawnParticle(Particle.CLOUD, at, count, spread, spread, spread, 0.05);
        world.spawnParticle(Particle.BLOCK, at, count, spread, spread, spread, 0, at.getBlock().getBlockData());
    }

    /** Ore / Dig / Tree Dash: a whoosh and one burst at the player's feet. */
    private static void dash(EffectUsedEvent event, Sound sound, Particle particle) {
        Location at = event.center().add(0, 0.2, 0);
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_BREEZE_WIND_BURST, 1f, 1.2f);
        world.playSound(at, sound, 1f, 1f);
        world.spawnParticle(Particle.CLOUD, at, 15, 0.3, 0.1, 0.3, 0.05);
        world.spawnParticle(particle, at, 20, 0.4, 0.3, 0.4, 0.1);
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
                    org.bukkit.Material.DIRT.createBlockData());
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

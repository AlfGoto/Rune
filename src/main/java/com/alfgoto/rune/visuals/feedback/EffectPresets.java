package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;

/** One preset per effect id: a burst at the center, a ring, or both. One burst per use, never one per block. */
final class EffectPresets {

    /** The height in blocks where the Ground Slam look stops growing. */
    private static final double SLAM_FULL_HEIGHT = 40;

    private final Map<String, Consumer<EffectUsedEvent>> presets = new HashMap<>();

    EffectPresets() {
        presets.put("great_dig", EffectPresets::greatDig);
        presets.put("auto_step", EffectPresets::autoStep);
        presets.put("great_fell", EffectPresets::greatFell);
        presets.put("bloom", EffectPresets::bloom);
        presets.put("blast_mine", event -> blast(event, 20, 0.8f));
        presets.put("great_blast", event -> blast(event, 45, 0.5f));
        presets.put("ore_dash", event -> dash(event, Sound.BLOCK_AMETHYST_BLOCK_CHIME, Particle.CRIT));
        presets.put("dig_dash", event -> dash(event, Sound.BLOCK_GRAVEL_BREAK, Particle.CLOUD));
        presets.put("tree_dash", event -> dash(event, Sound.ENTITY_PLAYER_ATTACK_SWEEP, Particle.HAPPY_VILLAGER));
        presets.put("dash", EffectPresets::footDash);
        presets.put("dash_glide", EffectPresets::glideDash);
        presets.put("worm_form_trail", EffectPresets::wormTrail);
        presets.put("zap", EffectPresets::zap);
        presets.put("moon_jump", EffectPresets::moonJump);
        presets.put("charged_jump_charge", EffectPresets::chargedJumpCharge);
        presets.put("charged_jump", EffectPresets::chargedJump);
        presets.put("turret", EffectPresets::turret);
        presets.put("storm_strike", EffectPresets::stormStrike);
        presets.put("thorns", EffectPresets::thorns);
        presets.put("veinminer", EffectPresets::veinminer);
        presets.put("treefeller", EffectPresets::treefeller);
        presets.put("tunnel", EffectPresets::tunnel);
        presets.put("sweep", EffectPresets::sweep);
        presets.put("cascade", EffectPresets::cascade);
        presets.put("leaf_fall", EffectPresets::leafFall);
        presets.put("plow", EffectPresets::plow);
        presets.put("sandworm", event -> bore(event, 0.7f, 30));
        presets.put("rift", event -> bore(event, 0.5f, 50));
        presets.put("tunneler", event -> bore(event, 0.9f, 20));
        presets.put("starbreaker", event -> bore(event, 0.6f, 40));
        presets.put("tidecarver", EffectPresets::tidecarver);
        presets.put("timberfall", EffectPresets::timberfall);
        presets.put("gourd_vein", EffectPresets::gourdVein);
        presets.put("ore_pull", EffectPresets::orePull);
        presets.put("warden_sonar", EffectPresets::wardenSonar);
        presets.put("allay_miner", EffectPresets::allayMiner);
        presets.put("allay_gardener", EffectPresets::allayGardener);
        presets.put("allay_digger", EffectPresets::allayDigger);
        presets.put("allay_harvester", EffectPresets::allayHarvester);
        presets.put("allay_forester", EffectPresets::allayForester);
        presets.put("allay_leaf_clearer", EffectPresets::allayLeafClearer);
        presets.put("allay_prospector", EffectPresets::allayProspector);
        presets.put("allay_guardian", EffectPresets::allayGuardian);
        presets.put("allay_medic", EffectPresets::allayMedic);
        presets.put("allay_marksman", EffectPresets::allayMarksman);
        presets.put("wither", EffectPresets::wither);
        presets.put("phantom_cloak", EffectPresets::phantomCloak);
        presets.put("execute", EffectPresets::execute);
        presets.put("flying_sword", EffectPresets::flyingSword);
        presets.put("flying_sword_trail", EffectPresets::flyingSwordTrail);
        presets.put("flying_sword_hum", EffectPresets::flyingSwordHum);
        presets.put("phoenix_burst", EffectPresets::phoenixBurst);
        presets.put("phoenix_ring", EffectPresets::phoenixRing);
        presets.put("phoenix_embers", EffectPresets::phoenixEmbers);
        presets.put("laser", event -> laser(event, Color.fromRGB(0xFF, 0x55, 0xFF)));
        // A wand's laser has the colour of its Rarity: wand_laser_common, wand_laser_uncommon…
        for (Rarity rarity : Rarity.values()) {
            Color colour = Color.fromRGB(rarity.color().value());
            presets.put("wand_laser_" + rarity.id(), event -> laser(event, colour));
        }
        presets.put("ore_bloom", EffectPresets::oreBloom);
        // Fishing Spots: one look per family (fired twice a second), and a splash when a spot appears.
        presets.put("fishing_spot_ocean", event -> fishingSpot(event, Color.fromRGB(0x55, 0xFF, 0xFF), null));
        presets.put("fishing_spot_cave", event -> fishingSpot(event, Color.fromRGB(0x55, 0xFF, 0xAA), Particle.GLOW));
        presets.put("fishing_spot_new", EffectPresets::fishingSpotNew);
        presets.put("ground_slam_start", EffectPresets::groundSlamStart);
        presets.put("ground_slam_fall", EffectPresets::groundSlamFall);
        presets.put("ground_slam", EffectPresets::groundSlam);
        presets.put("dive_bomb", EffectPresets::diveBomb);
        presets.put("harvest_wave", event -> harvest(event, 0.8f, 1.0f));
        presets.put("harvest_moon", event -> harvest(event, 0.6f, 1.4f));
        presets.put("verdant_regen", event -> verdant(event, Particle.HEART, 1, null));
        presets.put("verdant_food_heal", event -> verdant(event, Particle.HAPPY_VILLAGER, 8, Sound.ENTITY_PLAYER_BURP));
        presets.put("verdant_hunger_save", event -> verdant(event, Particle.COMPOSTER, 3, null));
        // Arrow Rain: the edge of the area when it is aimed, again when the volley falls, and its beams (Laser, wands).
        presets.put("arrow_rain", event -> rainEdge(event, Sound.ITEM_CROSSBOW_LOADING_END, 1.2f));
        presets.put("arrow_rain_volley", event -> rainEdge(event, Sound.ENTITY_ARROW_SHOOT, 0.6f));
        presets.put("arrow_rain_beam", event -> skyBeam(event, Color.fromRGB(0xFF, 0x55, 0xFF)));
        for (Rarity rarity : Rarity.values()) {
            Color colour = Color.fromRGB(rarity.color().value());
            presets.put("arrow_rain_beam_" + rarity.id(), event -> skyBeam(event, colour));
        }
    }

    void play(EffectUsedEvent event) {
        Consumer<EffectUsedEvent> preset = presets.get(event.effectId());
        if (preset != null) {
            preset.accept(event);
        }
    }

    /** Moon Jump:a ring of white glints where the player left the ground, and a soft high chime. */
    private static void moonJump(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.1, 0);
        World world = at.getWorld();
        ring(world, at, 0.6, Particle.END_ROD);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.5f, 1.8f);
    }

    /** Charged Jump, while charging: a ring at the feet that grows (radius 0.5 to 1.5), and a note that rises with it. */
    private static void chargedJumpCharge(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.1, 0);
        World world = at.getWorld();
        ring(world, at, event.radius(), Particle.WAX_OFF);
        float pitch = (float) Math.min(2, 0.5 + (event.radius() - 0.5) * 1.5);
        world.playSound(at, Sound.BLOCK_NOTE_BLOCK_BIT, 0.6f, pitch);
    }

    /** Charged Jump, the takeoff: a burst of wind. The radius is the blocks gained: the higher, the louder. */
    private static void chargedJump(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.1, 0);
        World world = at.getWorld();
        float power = (float) Math.min(1, event.radius() / 40);
        ring(world, at, 0.8 + power, Particle.CLOUD);
        world.spawnParticle(Particle.GUST, at, 1);
        world.playSound(at, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 0.8f + power, 1.4f - 0.6f * power);
        world.playSound(at, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.5f + power, 1f);
    }

    /** A Fishing Spot:a ring of dust on the water, wakes and splashes inside. {@code extra} = a family sparkle. */
    private static void fishingSpot(EffectUsedEvent event, Color colour, Particle extra) {
        Location at = event.center();
        World world = at.getWorld();
        double radius = event.radius();
        Particle.DustOptions dust = new Particle.DustOptions(colour, 1.0f);
        for (int i = 0; i < 16; i++) {
            double angle = 2 * Math.PI * i / 16;
            world.spawnParticle(Particle.DUST,
                    at.clone().add(Math.cos(angle) * radius, 0.1, Math.sin(angle) * radius), 1, 0, 0, 0, 0, dust);
        }
        world.spawnParticle(Particle.FISHING, at, 8, radius / 2, 0, radius / 2, 0.02);
        world.spawnParticle(Particle.SPLASH, at.clone().add(0, 0.1, 0), 8, radius / 2, 0, radius / 2, 0);
        world.spawnParticle(Particle.BUBBLE_POP, at.clone().add(0, 0.15, 0), 3, radius / 2, 0, radius / 2, 0.01);
        if (extra != null) {
            world.spawnParticle(extra, at.clone().add(0, 0.5, 0), 2, radius / 2, 0.3, radius / 2, 0);
        }
    }

    /** A Fishing Spot appears: a burst of water and a fish splash. */
    private static void fishingSpotNew(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.SPLASH, at.clone().add(0, 0.2, 0), 40, 0.8, 0.1, 0.8, 0);
        world.playSound(at, Sound.ENTITY_FISH_SWIM, 1.0f, 0.8f);
        world.playSound(at, Sound.ENTITY_GENERIC_SPLASH, 0.4f, 1.4f);
    }

    /** Auto-step: a small puff and a soft hop at the feet, on each high step. */
    private static void autoStep(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.1, 0);
        at.getWorld().playSound(at, Sound.ENTITY_BREEZE_JUMP, 0.2f, 1.7f);
        at.getWorld().spawnParticle(Particle.CLOUD, at, 4, 0.25, 0.02, 0.25, 0.01);
    }

    /** Dash Rune: a short whoosh, a puff of white smoke at the feet and small gusts at the waist. */
    private static void footDash(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_BREEZE_JUMP, 0.6f, 1.5f);
        world.spawnParticle(Particle.POOF, at.clone().add(0, 0.2, 0), 10, 0.25, 0.1, 0.25, 0.03);
        world.spawnParticle(Particle.SMALL_GUST, at.clone().add(0, 0.9, 0), 3, 0.2, 0.3, 0.2, 0);
    }

    /** Dash Rune while gliding: a sharp burst of air and blue flames, on top of the rocket's own trail. */
    private static void glideDash(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_BREEZE_SHOOT, 0.9f, 0.7f);
        world.spawnParticle(Particle.GUST, at, 1);
        world.spawnParticle(Particle.SOUL_FIRE_FLAME, at, 25, 0.3, 0.3, 0.3, 0.08);
    }

    /** Ground Slam: the player dives. */
    private static void groundSlamStart(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().playSound(at, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 0.8f, 0.6f);
        at.getWorld().spawnParticle(Particle.GUST, at, 1);
    }

    /** Ground Slam: a short trail above the falling player. */
    private static void groundSlamFall(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().spawnParticle(Particle.CLOUD, at.clone().add(0, 1.5, 0), 6, 0.25, 0.6, 0.25, 0.01);
    }

    /**
     * Ground Slam: rings of cracked ground out to the reach (the radius), and a heavy sound. The path starts where
     * the fall started, so the higher the fall, the more debris and the deeper the sound.
     */
    private static void groundSlam(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        double height = event.path().isEmpty() ? 0 : Math.max(0, event.path().get(0).getY() - at.getY());
        float power = (float) Math.min(1, height / SLAM_FULL_HEIGHT);
        Block under = at.clone().add(0, -0.2, 0).getBlock();
        BlockData ground = under.getType().isAir() ? Material.DIRT.createBlockData() : under.getBlockData();

        world.playSound(at, height < 12 ? Sound.ITEM_MACE_SMASH_GROUND : Sound.ITEM_MACE_SMASH_GROUND_HEAVY,
                1f + power, 1.1f - 0.5f * power);
        world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.3f + power, 0.7f - 0.2f * power);

        world.spawnParticle(Particle.BLOCK, at.clone().add(0, 0.2, 0), 30 + (int) (90 * power),
                0.8, 0.2, 0.8, 0, ground);
        if (power >= 0.5f) {
            world.spawnParticle(Particle.EXPLOSION, at.clone().add(0, 0.5, 0), 3, 0.8, 0.2, 0.8, 0);
        }
        int perPillar = 2 + (int) (4 * power);
        for (double radius = 1.5; radius <= event.radius(); radius += 1.5) {
            crackRing(world, at, radius, ground, perPillar);
        }
        crackRing(world, at, event.radius(), ground, perPillar);
    }

    /** Dive Bomb: a big blast, then smoke and sparks at the reach (the radius). Particles only, no fire. */
    private static void diveBomb(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.8f);
        world.playSound(at, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 1.5f, 1.2f);
        world.spawnParticle(Particle.EXPLOSION_EMITTER, at.clone().add(0, 0.8, 0), 1);
        double radius = event.radius();
        int points = (int) Math.max(12, radius * 7);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            Location spot = at.clone().add(Math.cos(angle) * radius, 0.3, Math.sin(angle) * radius);
            world.spawnParticle(Particle.LARGE_SMOKE, spot, 2, 0.15, 0.1, 0.15, 0.01);
            world.spawnParticle(Particle.FIREWORK, spot, 1, 0.1, 0.1, 0.1, 0.08);
        }
    }

    /** One ring of dust pillars of the ground block, about one every 1.2 blocks, with a little smoke. */
    private static void crackRing(World world, Location at, double radius, BlockData ground, int perPillar) {
        int points = (int) Math.max(8, radius * 5);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            Location spot = at.clone().add(Math.cos(angle) * radius, 0.1, Math.sin(angle) * radius);
            world.spawnParticle(Particle.DUST_PILLAR, spot, perPillar, 0.2, 0, 0.2, 0, ground);
            if (i % 3 == 0) {
                world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, spot, 1, 0.1, 0, 0.1, 0.01);
            }
        }
    }

    /** Phantom Dagger: the player fades into a puff of smoke. */
    private static void phantomCloak(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().playSound(at, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.7f, 1.4f);
        at.getWorld().spawnParticle(Particle.LARGE_SMOKE, at, 14, 0.3, 0.6, 0.3, 0.02);
    }

    /** Kingsblade on a weak mob: a heavy blow, red dust and a low chime. */
    private static void execute(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().playSound(at, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0f, 0.6f);
        at.getWorld().spawnParticle(Particle.DUST, at, 16, 0.3, 0.5, 0.3, new Particle.DustOptions(Color.RED, 1.3f));
    }

    /** Thorns: a small spray of sparks on the attacker. The hit sound is played by the Rune code. */
    private static void thorns(EffectUsedEvent event) {
        event.center().getWorld().spawnParticle(Particle.CRIT, event.center(), 12, 0.3, 0.4, 0.3, 0.2);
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

    /** Zap: an electric arc from the player's chest to the target (the event center), plus a crackle. */
    private static void zap(EffectUsedEvent event) {
        Location to = event.center();
        World world = to.getWorld();
        Location from = event.player().getLocation().add(0, 1.2, 0);
        if (from.getWorld() != world) {
            return;
        }
        var step = to.toVector().subtract(from.toVector());
        int points = (int) Math.max(4, step.length() * 4);
        step.multiply(1.0 / points);
        Location at = from.clone();
        for (int i = 0; i <= points; i++) {
            // A small jitter makes the line look like lightning.
            world.spawnParticle(Particle.ELECTRIC_SPARK, at, 1, 0.12, 0.12, 0.12, 0);
            at.add(step);
        }
        world.spawnParticle(Particle.ELECTRIC_SPARK, to, 12, 0.3, 0.4, 0.3, 0.2);
        world.playSound(to, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, 0.4f, 1.8f);
        world.playSound(from, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.6f, 1.6f);
    }

    /** Storm armor: a bolt of sparks falls on the target (the event center), with thunder. */
    private static void stormStrike(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        for (double y = 0; y <= 4; y += 0.5) {
            world.spawnParticle(Particle.ELECTRIC_SPARK, at.clone().add(0, y, 0), 3, 0.15, 0.1, 0.15, 0.02);
        }
        world.spawnParticle(Particle.ELECTRIC_SPARK, at.clone().add(0, 1, 0), 20, 0.4, 0.5, 0.4, 0.3);
        world.playSound(at, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5f, 1.6f);
    }

    private static void allayGardener(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ALLAY_ITEM_GIVEN, 1f, 1.8f);
        world.playSound(at, Sound.ITEM_BONE_MEAL_USE, 1f, 1.0f);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at, 12, 0.4, 0.3, 0.4, 0);
        for (var block : event.blocks()) {
            world.spawnParticle(Particle.HAPPY_VILLAGER, block.getLocation().add(0.5, 0.5, 0.5), 14, 0.4, 0.4, 0.4, 0);
        }
    }

    private static void allayDigger(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ALLAY_ITEM_GIVEN, 1f, 1.2f);
        world.playSound(at, Sound.ITEM_SHOVEL_FLATTEN, 1f, 1.0f);
        world.spawnParticle(Particle.POOF, at, 8, 0.3, 0.3, 0.3, 0.02);
        for (var block : event.blocks()) {
            world.spawnParticle(
                    Particle.BLOCK, block.getLocation().add(0.5, 0.6, 0.5), 20, 0.3, 0.3, 0.3, 0, block.getBlockData());
        }
    }

    private static void allayHarvester(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ALLAY_ITEM_GIVEN, 1f, 1.6f);
        world.playSound(at, Sound.ITEM_CROP_PLANT, 1f, 1.0f);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at, 12, 0.4, 0.3, 0.4, 0);
        for (var block : event.blocks()) {
            world.spawnParticle(Particle.COMPOSTER, block.getLocation().add(0.5, 0.6, 0.5), 10, 0.3, 0.3, 0.3, 0.1);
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

    /** Allay Forester: a chime and happy particles on each planted sapling. */
    private static void allayForester(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ALLAY_ITEM_GIVEN, 1f, 1.2f);
        world.playSound(at, Sound.ITEM_BONE_MEAL_USE, 1f, 1f);
        for (var block : event.blocks()) {
            world.spawnParticle(Particle.HAPPY_VILLAGER, block.getLocation().add(0.5, 0.5, 0.5), 15, 0.4, 0.4, 0.4, 0);
        }
    }

    /** Allay Leaf Clearer: a chime and a green burst over the canopy, plus a puff on a sample of the leaves. */
    private static void allayLeafClearer(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ALLAY_ITEM_GIVEN, 1f, 1.4f);
        world.playSound(at, Sound.BLOCK_AZALEA_LEAVES_BREAK, 1.5f, 0.8f);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at, 40, 1.5, 1.5, 1.5, 0);
        int shown = 0;
        for (var block : event.blocks()) {
            if (shown++ % 3 == 0) {
                world.spawnParticle(
                        Particle.HAPPY_VILLAGER, block.getLocation().add(0.5, 0.5, 0.5), 3, 0.3, 0.3, 0.3, 0);
            }
        }
    }

    /** Allay Prospector: a soft chime and a few sparks where the Allay arrives, a glint on the ore. */
    private static void allayProspector(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ALLAY_AMBIENT_WITH_ITEM, 1f, 1.5f);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
        world.spawnParticle(Particle.END_ROD, at, 12, 0.4, 0.4, 0.4, 0.02);
        for (var block : event.blocks()) {
            world.spawnParticle(Particle.WAX_OFF, block.getLocation().add(0.5, 0.5, 0.5), 10, 0.4, 0.4, 0.4, 0);
        }
    }

    /**
     * A laser beam (Laser Rune, wands): dust in {@code colour} (the Rarity colour of the tooltip) along the beam's path
     * (straight, or bent by Homing). About 2 points per block, at most about 400 points, so a 200-block beam stays cheap.
     */
    private static void laser(EffectUsedEvent event, Color colour) {
        List<Location> path = event.path();
        if (path.size() < 2) {
            return;
        }
        World world = event.center().getWorld();
        // Drawn from a bit under its start (the eyes, or the Allay), so the player sees the beam.
        Location from = path.get(0).add(0, -0.15, 0);
        double perBlock = Math.min(2, 400 / Math.max(1, event.radius()));
        Particle.DustOptions dust = new Particle.DustOptions(colour, 1.0f);
        Location at = from.clone();
        for (Location next : path.subList(1, path.size())) {
            var step = next.toVector().subtract(at.toVector());
            int points = (int) Math.max(1, Math.round(step.length() * perBlock));
            step.multiply(1.0 / points);
            for (int i = 0; i < points; i++) {
                world.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust);
                at.add(step);
            }
        }
        world.spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, dust);
        world.playSound(from, Sound.ENTITY_BLAZE_SHOOT, 0.6f, 2f);
    }

    /** Arrow Rain: a full circle of dust at the radius (the center is on the ground), and one sound. */
    private static void rainEdge(EffectUsedEvent event, Sound sound, float pitch) {
        Location at = event.center();
        World world = at.getWorld();
        double radius = event.radius();
        int points = (int) Math.max(24, radius * 10);
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0xFF, 0x55, 0xFF), 1.4f);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            world.spawnParticle(Particle.DUST,
                    at.clone().add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius), 1, 0, 0, 0, 0, dust);
        }
        world.playSound(at, sound, 1.5f, pitch);
    }

    /** Arrow Rain with a laser: a straight beam from the sky down to its end (the center; radius = its length). */
    private static void skyBeam(EffectUsedEvent event, Color colour) {
        Location end = event.center();
        World world = end.getWorld();
        int points = (int) Math.max(2, Math.min(100, event.radius() * 2));
        Particle.DustOptions dust = new Particle.DustOptions(colour, 1.0f);
        for (int i = 0; i <= points; i++) {
            world.spawnParticle(Particle.DUST, end.clone().add(0, event.radius() * i / points, 0), 1, 0, 0, 0, 0, dust);
        }
        world.playSound(end, Sound.ENTITY_BLAZE_SHOOT, 0.3f, 2f);
    }

    /** Allay Guardian: a bright arc of sparks from the center (the Allay) to the hit mob, a crackle and a burst on it. */
    private static void allayGuardian(EffectUsedEvent event) {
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

    /** Allay Marksman: a bow twang and a few sparks on the Allay as it looses its arrow. */
    private static void allayMarksman(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.CRIT, at, 6, 0.15, 0.15, 0.15, 0.1);
        world.playSound(at, Sound.ENTITY_ARROW_SHOOT, 0.7f, 1.4f);
    }

    /** Phoenix Bow: a flame puff and sound where the arrow landed (the rings follow: phoenix_ring). */
    private static void phoenixBurst(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.FLAME, at, 15, 0.3, 0.3, 0.3, 0.05);
        world.playSound(at, Sound.ITEM_FIRECHARGE_USE, 1f, 0.8f);
    }

    /** Phoenix Bow: one flame ring at {@code radius} around the landing spot (the zone grows ring by ring). */
    private static void phoenixRing(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        double radius = event.radius();
        int points = (int) Math.max(8, radius * 12);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            world.spawnParticle(Particle.FLAME, at.getX() + Math.cos(angle) * radius, at.getY() + 0.1,
                    at.getZ() + Math.sin(angle) * radius, 1, 0, 0.05, 0, 0.01);
        }
    }

    /** Phoenix Bow: a few embers rise inside the zone while it burns. */
    private static void phoenixEmbers(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        double spread = event.radius() * 0.6;
        world.spawnParticle(Particle.SMALL_FLAME, at, 6, spread, 0.2, spread, 0.02);
        world.spawnParticle(Particle.LAVA, at, 2, spread, 0.2, spread, 0);
    }

    /** Wither: dark smoke on the mob each second it loses health. */
    private static void wither(EffectUsedEvent event) {
        event.center().getWorld().spawnParticle(Particle.SQUID_INK, event.center(), 6, 0.3, 0.4, 0.3, 0.02);
        event.center().getWorld().spawnParticle(Particle.LARGE_SMOKE, event.center(), 4, 0.3, 0.4, 0.3, 0.01);
    }

    /** Flying Sword takes off or lands: a burst of cloud and a sword hum under the feet. */
    private static void flyingSword(EffectUsedEvent event) {
        World world = event.center().getWorld();
        world.spawnParticle(Particle.CLOUD, event.center(), 12, 0.6, 0.1, 0.6, 0.05);
        world.playSound(event.center(), Sound.ITEM_TRIDENT_RIPTIDE_1, 0.5f, 1.6f);
    }

    /** Flying Sword parked or taken back: a soft sword hum. */
    private static void flyingSwordHum(EffectUsedEvent event) {
        event.center().getWorld().playSound(event.center(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 0.7f);
    }

    /** Flying Sword in flight: a soft cloud trail under the sword. */
    private static void flyingSwordTrail(EffectUsedEvent event) {
        event.center().getWorld().spawnParticle(Particle.CLOUD, event.center(), 2, 0.5, 0.05, 0.5, 0.005);
    }

    /** Allay Medic: a red potion arcs from the Allay to the player and bursts in hearts. {@code blocks} = the player's block. */
    private static void allayMedic(EffectUsedEvent event) {
        if (event.blocks().isEmpty()) {
            return;
        }
        Location from = event.center();
        World world = from.getWorld();
        Location to = event.blocks().get(0).getLocation().add(0.5, 1.0, 0.5);
        var step = to.toVector().subtract(from.toVector());
        int points = (int) Math.max(4, step.length() * 3);
        step.multiply(1.0 / points);
        Location at = from.clone();
        for (int i = 0; i <= points; i++) {
            world.spawnParticle(Particle.INSTANT_EFFECT, at, 1, 0.05, 0.05, 0.05, 0);
            at.add(step);
        }
        world.spawnParticle(Particle.HEART, to, 4, 0.3, 0.4, 0.3, 0);
        world.spawnParticle(Particle.INSTANT_EFFECT, to, 15, 0.3, 0.5, 0.3, 0.1);
        world.playSound(from, Sound.ENTITY_SPLASH_POTION_THROW, 0.8f, 1.4f);
        world.playSound(to, Sound.ENTITY_SPLASH_POTION_BREAK, 0.8f, 1.2f);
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

    /** Worm Form: a few dirt particles on the worm's body (the event center). */
    private static void wormTrail(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().spawnParticle(
                Particle.BLOCK, at, 8, 0.3, 0.3, 0.3, 0, Material.DIRT.createBlockData());
    }


    /** Veinminer: sparks on a few blocks of the vein (capped), one chime. */
    private static void veinminer(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.8f);
        world.playSound(at, Sound.BLOCK_STONE_BREAK, 1.5f, 0.7f);
        world.spawnParticle(Particle.CRIT, at, 15, 0.4, 0.4, 0.4, 0.2);
        spark(event, Particle.ELECTRIC_SPARK, 12, 4);
    }

    /** Treefeller: a crack, a sweep and sparkles at the felled log, sparkles on a few blocks of the tree. */
    private static void treefeller(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_WOOD_BREAK, 2f, 0.6f);
        world.playSound(at, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.7f);
        world.spawnParticle(Particle.SWEEP_ATTACK, at, 3, 0.4, 0.4, 0.4, 0);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at, 20, 0.6, 0.6, 0.6, 0);
        spark(event, Particle.HAPPY_VILLAGER, 12, 4);
    }

    /** Tunnel: a dust burst at the dug block, one gravel sound. */
    private static void tunnel(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_GRAVEL_BREAK, 1.5f, 0.7f);
        world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.4f, 1.6f);
        world.spawnParticle(Particle.CLOUD, at, 15, 0.5, 0.5, 0.5, 0.04);
        world.spawnParticle(Particle.BLOCK, at, 30, 0.6, 0.6, 0.6, 0, at.getBlock().getBlockData());
    }

    /** Turret: a slash around the placed sword (one per swing), a small puff when it is placed or removed. */
    private static void turret(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.5, 0);
        World world = at.getWorld();
        if (event.blocks().isEmpty()) {
            world.spawnParticle(Particle.CLOUD, at, 8, 0.2, 0.2, 0.2, 0.02);
            return;
        }
        world.playSound(at, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 1.0f);
        double spread = Math.max(0.5, event.radius() / 2.0);
        world.spawnParticle(Particle.SWEEP_ATTACK, at, 3, spread, 0.2, spread, 0);
    }

    /** Sweep (and Scythe): one sweeping slash over the crops, one sound. */
    private static void sweep(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 1.2f);
        world.playSound(at, Sound.ITEM_CROP_PLANT, 1f, 0.9f);
        double spread = Math.max(0.5, event.radius() / 2.0);
        world.spawnParticle(Particle.SWEEP_ATTACK, at, 4, spread, 0.2, spread, 0);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at, 10, spread, 0.3, spread, 0);
    }

    /** Cascade: a puff at the broken block and a few sparkles along the falling column. */
    private static void cascade(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_BAMBOO_BREAK, 1.5f, 0.8f);
        world.spawnParticle(Particle.CLOUD, at, 8, 0.3, 0.3, 0.3, 0.03);
        spark(event, Particle.HAPPY_VILLAGER, 6, 3);
    }

    /** Leaf Fall: leaves drift down around the log. */
    private static void leafFall(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_AZALEA_LEAVES_BREAK, 1.5f, 0.8f);
        double spread = Math.max(1, event.radius() / 2.0);
        world.spawnParticle(Particle.BLOCK, at.clone().add(0, 1, 0), 30, spread, spread, spread, 0,
                Material.OAK_LEAVES.createBlockData());
        world.spawnParticle(Particle.HAPPY_VILLAGER, at, 10, spread, spread, spread, 0);
    }

    /** Sandworm / Rift / Tunneler / Starbreaker: a rumble and a dust burst at the first block, sparks along the tunnel. */
    private static void bore(EffectUsedEvent event, float pitch, int count) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_GRAVEL_BREAK, 1.5f, pitch);
        world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.5f, pitch + 0.5f);
        world.spawnParticle(Particle.CLOUD, at, count / 2, 0.6, 0.6, 0.6, 0.05);
        world.spawnParticle(Particle.BLOCK, at, count, 0.7, 0.7, 0.7, 0, at.getBlock().getBlockData());
        spark(event, Particle.CRIT, 12, 3);
    }

    /** Tidecarver: a watery burst and a ring at the sphere's edge. */
    private static void tidecarver(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_GENERIC_SPLASH, 1.2f, 0.8f);
        world.playSound(at, Sound.BLOCK_GRAVEL_BREAK, 1.5f, 0.6f);
        world.spawnParticle(Particle.BUBBLE_POP, at, 40, 1, 1, 1, 0.1);
        world.spawnParticle(Particle.BLOCK, at, 30, 1, 1, 1, 0, at.getBlock().getBlockData());
        double radius = Math.max(1, event.radius());
        int points = (int) Math.max(16, radius * 6);
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            world.spawnParticle(Particle.SPLASH, at.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius),
                    1, 0, 0.1, 0, 0);
        }
    }

    /** Timberfall: a big crack and sweep at the cut log, leaves and sparkles on a few blocks of the tree. */
    private static void timberfall(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_WOOD_BREAK, 2f, 0.5f);
        world.playSound(at, Sound.ENTITY_WITHER_BREAK_BLOCK, 0.8f, 0.8f);
        world.spawnParticle(Particle.SWEEP_ATTACK, at, 5, 0.6, 0.6, 0.6, 0);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at, 30, 0.8, 0.8, 0.8, 0);
        spark(event, Particle.HAPPY_VILLAGER, 16, 4);
    }

    /** Gourd Vein: a squelchy burst of melon bits at the first fruit, sparks on a few more. */
    private static void gourdVein(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_WOOD_BREAK, 1.2f, 1.3f);
        world.playSound(at, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 0.9f);
        world.spawnParticle(Particle.BLOCK, at, 25, 0.5, 0.5, 0.5, 0, Material.MELON.createBlockData());
        world.spawnParticle(Particle.SWEEP_ATTACK, at, 3, 0.4, 0.4, 0.4, 0);
        spark(event, Particle.HAPPY_VILLAGER, 10, 4);
    }

    /** Ore Pull: a deep pull sound and a swirl at the player, one spark per pulled ore (capped). */
    private static void orePull(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.4f);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1.2f, 0.8f);
        world.spawnParticle(Particle.PORTAL, at, 40, 0.5, 0.8, 0.5, 0.5);
        spark(event, Particle.ELECTRIC_SPARK, 12, 6);
    }

    /** Warden sonar: a low pulse sound and one expanding ring around the player. */
    private static void wardenSonar(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_WARDEN_SONIC_CHARGE, 0.8f, 1.5f);
        world.playSound(at, Sound.BLOCK_SCULK_SENSOR_CLICKING, 1.2f, 0.7f);
        world.spawnParticle(Particle.SCULK_SOUL, at, 12, 0.4, 0.4, 0.4, 0.05);
        double radius = Math.max(2, Math.min(event.radius(), 8));
        int points = 32;
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            world.spawnParticle(Particle.SCULK_CHARGE_POP,
                    at.clone().add(Math.cos(angle) * radius, -0.8, Math.sin(angle) * radius), 1, 0, 0, 0, 0);
        }
    }

    /** A small burst on a few evenly spread blocks of the event (never one per block). */
    private static void spark(EffectUsedEvent event, Particle particle, int maxBlocks, int count) {
        var blocks = event.blocks();
        if (blocks.isEmpty()) {
            return;
        }
        int step = Math.max(1, (blocks.size() + maxBlocks - 1) / maxBlocks);
        World world = event.center().getWorld();
        for (int i = 0; i < blocks.size(); i += step) {
            world.spawnParticle(particle, blocks.get(i).getLocation().add(0.5, 0.5, 0.5), count, 0.3, 0.3, 0.3, 0.05);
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

    /** Bloom: a bone-meal sound, a green burst at the player, an expanding green ring and sparkles on a few crops. */
    private static void bloom(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ITEM_BONE_MEAL_USE, 1.5f, 0.9f);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 1.8f);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 1, 0), 60, 1.5, 0.8, 1.5, 0);
        ring(world, at.clone().add(0, 0.2, 0), Math.max(2, Math.min(event.radius(), 10)), Particle.HAPPY_VILLAGER);
        spark(event, Particle.HAPPY_VILLAGER, 12, 6);
    }

    /** Ore Bloom: one chime, then a glint and a burst on each new ore of the event (one event per mined block). */
    private static void oreBloom(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_AMETHYST_CLUSTER_PLACE, 1.2f, 1.2f);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.5f);
        List<Location> spots = new ArrayList<>();
        for (var block : event.blocks()) {
            spots.add(block.getLocation().add(0.5, 0.5, 0.5));
        }
        for (Location spot : spots) {
            world.spawnParticle(Particle.HAPPY_VILLAGER, spot, 20, 0.5, 0.5, 0.5, 0);
            world.spawnParticle(Particle.END_ROD, spot, 10, 0.5, 0.5, 0.5, 0.05);
            world.spawnParticle(Particle.WAX_OFF, spot, 15, 0.5, 0.5, 0.5, 0);
        }
    }

    /** Verdant armor: a few particles around the player, with an optional sound. Small: these fire often. */
    private static void verdant(EffectUsedEvent event, Particle particle, int count, Sound sound) {
        Location at = event.player().getLocation().add(0, 1.2, 0);
        World world = at.getWorld();
        world.spawnParticle(particle, at, count, 0.3, 0.4, 0.3, 0);
        if (sound != null) {
            world.playSound(at, sound, 0.6f, 1.2f);
        }
    }

    /** Harvest Wave / Harvest Moon / Eden: a wide ring that sweeps out from the player, slashes and gold sparkles. */
    private static void harvest(EffectUsedEvent event, float pitch, float volume) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ITEM_CROP_PLANT, 1.5f * volume, pitch);
        world.playSound(at, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f * volume, pitch + 0.3f);
        world.spawnParticle(Particle.SWEEP_ATTACK, at.clone().add(0, 0.6, 0), 8, 1.5, 0.2, 1.5, 0);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 0.8, 0), 40, 2, 0.5, 2, 0);
        double radius = Math.max(2, Math.min(event.radius(), 12));
        ring(world, at.clone().add(0, 0.3, 0), radius, Particle.SWEEP_ATTACK);
        ring(world, at.clone().add(0, 0.3, 0), radius * 0.6, Particle.HAPPY_VILLAGER);
        world.spawnParticle(Particle.WAX_ON, at.clone().add(0, 1, 0), 20, radius / 3, 0.6, radius / 3, 0);
    }

    /** One ring of particles (at most 24 points). */
    private static void ring(World world, Location center, double radius, Particle particle) {
        int points = (int) Math.min(24, Math.max(12, radius * 4));
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            world.spawnParticle(particle, center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius),
                    1, 0, 0.05, 0, 0);
        }
    }
}

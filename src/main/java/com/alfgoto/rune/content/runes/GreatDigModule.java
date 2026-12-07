package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.MultiBreak;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;

/**
 * Great Dig / Grand creusement (docs/jobs/excavation.md), an Active Rune, Legendary, shovel only. The value is the
 * radius in blocks (config {@code runes.great_dig}). The click digs a sphere of shovel blocks around the block the
 * player looks at, through {@link MultiBreak}: full Job XP, Mastery and a Cache roll for every block, tool wear
 * (stopping when the shovel is Broken), and Finds at the area multiplier (x0.25). Not looking at a shovel block in
 * reach: nothing happens and no cooldown.
 */
@AutoService(RuneModule.class)
public final class GreatDigModule implements RuneModule {

    static final String ID = "great_dig";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class);
    }

    /** A block a shovel digs: not air, a fluid or unbreakable (bedrock...). */
    static boolean isDiggable(Block block) {
        return Tag.MINEABLE_SHOVEL.isTagged(block.getType()) && block.getType().getHardness() >= 0;
    }

    /** The shovel blocks within {@code radius} of {@code center} (the centre included), nearest first. */
    static List<Block> sphere(Block center, int radius) {
        List<Block> blocks = new ArrayList<>();
        int limit = radius * radius;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z > limit) {
                        continue;
                    }
                    Block block = center.getRelative(x, y, z);
                    if (isDiggable(block)) {
                        blocks.add(block);
                    }
                }
            }
        }
        blocks.sort(Comparator.comparingInt((Block b) -> {
            int dx = b.getX() - center.getX();
            int dy = b.getY() - center.getY();
            int dz = b.getZ() - center.getZ();
            return dx * dx + dy * dy + dz * dz;
        }));
        return blocks;
    }

    /** The shovel block the player looks at within {@code reach} blocks, or null. */
    private static Block lookedAt(Player player, double reach) {
        Location eye = player.getEyeLocation();
        RayTraceResult hit =
                player.getWorld().rayTraceBlocks(eye, eye.getDirection(), reach, FluidCollisionMode.NEVER, true);
        if (hit == null || hit.getHitBlock() == null || !isDiggable(hit.getHitBlock())) {
            return null;
        }
        return hit.getHitBlock();
    }

    private static void announce(Block center) {
        Location at = center.getLocation().add(0.5, 0.5, 0.5);
        var world = center.getWorld();
        world.playSound(at, Sound.BLOCK_GRAVEL_BREAK, 2f, 0.6f);
        world.playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.6f, 1.4f);
        world.spawnParticle(Particle.BLOCK, at, 60, 1, 1, 1, 0, center.getBlockData());
        world.spawnParticle(Particle.CLOUD, at, 20, 1, 1, 1, 0.05);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var base = config.runeNumber(ID, "base");
        var perRank = config.runeNumber(ID, "per-rank");
        var maxRank = config.runeNumber(ID, "max-rank");
        var cooldown = config.runeNumber(ID, "cooldown");
        var cooldownPerRank = config.runeNumber(ID, "cooldown-per-rank");
        var reach = config.runeNumber(ID, "reach");
        if (base.isEmpty()
                || perRank.isEmpty()
                || maxRank.isEmpty()
                || cooldown.isEmpty()
                || cooldownPerRank.isEmpty()
                || reach.isEmpty()) {
            ctx.logger().severe("Config 'runes." + ID + "' needs base, per-rank, max-rank, cooldown,"
                    + " cooldown-per-rank and reach numbers. Rune '" + ID + "' is not registered.");
            return;
        }
        ItemRegistry items = ctx.get(ItemRegistry.class);
        MultiBreak multiBreak = new MultiBreak(ctx.get(Triggers.class));
        var isBroken = ctx.get(BrokenToolListener.class);
        // `when` finds the target (same click), `does` digs the sphere.
        Map<UUID, Block> found = new HashMap<>();
        Effect<RuneClickEvent> effect = ctx.get(EffectRegistry.class)
                .register(Effect.builder(ID, EffectTriggers.CLICK)
                        .when(context -> {
                            UUID player = context.player().getUniqueId();
                            Block target = lookedAt(context.player(), reach.getAsDouble());
                            if (target == null) {
                                found.remove(player);
                                context.player()
                                        .sendActionBar(Component.translatable(
                                                        "rune.feedback.great_dig_none",
                                                        "Look at a block to dig within %s blocks",
                                                        Component.text((int) reach.getAsDouble()))
                                                .color(NamedTextColor.RED));
                                return false;
                            }
                            found.put(player, target);
                            return true;
                        })
                        .does(context -> {
                            Block target = found.remove(context.player().getUniqueId());
                            if (target != null) {
                                announce(target);
                                multiBreak.breakAll(
                                        context.player(),
                                        sphere(target, (int) context.value()),
                                        tool -> items.of(tool).isPresent() && !isBroken.isBroken(tool));
                            }
                        }));
        // Model: assets/rune/items/great_dig.json, layered with the Rank (docs/art-direction.md, "Runes").
        ctx.get(RuneRegistry.class)
                .register(Rune.active(
                        new RuneItem(ID, Rarity.LEGENDARY, Material.PAPER, ID),
                        effect.with(
                                base.getAsDouble(),
                                perRank.getAsDouble(),
                                (int) Math.max(1, maxRank.getAsDouble())),
                        Set.of(Fit.SHOVEL),
                        null,
                        RankValues.of(cooldown.getAsDouble(), cooldownPerRank.getAsDouble())));
    }
}

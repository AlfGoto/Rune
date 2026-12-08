package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.blocktracking.CropGrowth;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;

/**
 * Bloom (docs/jobs/farming.md): an Active hoe Rune. The click grows every crop within the radius by one stage;
 * sugar cane and cactus gain one block. The value is the radius. Every crop it pushes is tagged like bone meal
 * ({@link CropGrowth#markBoosted}): x0.25 XP and Mastery. Numbers: config {@code runes.bloom}.
 */
@AutoService(RuneModule.class)
public final class BloomModule implements RuneModule {

    private static final String ID = "bloom";
    private static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                ItemsModule.class,
                EffectsModule.class,
                TriggersModule.class,
                BlockTrackingModule.class,
                CustomBlocksModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var base = config.runeNumber(ID, "base");
        var perRank = config.runeNumber(ID, "per-rank");
        var maxRank = config.runeNumber(ID, "max-rank");
        var cooldown = config.runeNumber(ID, "cooldown");
        var cooldownPerRank = config.runeNumber(ID, "cooldown-per-rank");
        var height = config.runeNumber(ID, "height");
        var maxBlocks = config.runeNumber(ID, "max-blocks");
        var maxHeight = config.runeNumber(ID, "max-height");
        if (base.isEmpty()
                || perRank.isEmpty()
                || maxRank.isEmpty()
                || cooldown.isEmpty()
                || cooldownPerRank.isEmpty()
                || height.isEmpty()
                || maxBlocks.isEmpty()
                || maxHeight.isEmpty()) {
            ctx.logger().severe("Config 'runes." + ID + "' needs base, per-rank, max-rank, cooldown,"
                    + " cooldown-per-rank, height, max-blocks and max-height numbers. Rune '" + ID + "' is not registered.");
            return;
        }
        BlockTracker tracker = ctx.get(BlockTracker.class);
        CustomBlocks custom = ctx.get(CustomBlocks.class);
        // `when` checks there is something to grow, `does` scans again and grows it.
        // Nothing to grow: a message and no cooldown.
        int scanHeight = (int) height.getAsDouble();
        int scanMax = (int) maxBlocks.getAsDouble();
        int stackMax = (int) maxHeight.getAsDouble();
        Effect<RuneClickEvent> effect = ctx.get(EffectRegistry.class)
                .register(Effect.builder(ID, EffectTriggers.CLICK)
                        .when(context -> {
                            Player player = context.player();
                            List<Block> crops = scan(
                                    player.getLocation().getBlock(),
                                    (int) context.value(),
                                    scanHeight,
                                    scanMax,
                                    stackMax,
                                    custom);
                            if (crops.isEmpty()) {
                                player.sendActionBar(Component.translatable(
                                                "rune.feedback.bloom_none",
                                                "No crop to grow within %s blocks",
                                                Component.text((int) context.value()))
                                        .color(NamedTextColor.RED));
                                return false;
                            }
                            return true;
                        })
                        .does(context -> {
                            Player player = context.player();
                            for (Block crop : scan(
                                    player.getLocation().getBlock(),
                                    (int) context.value(),
                                    scanHeight,
                                    scanMax,
                                    stackMax,
                                    custom)) {
                                grow(tracker, crop);
                            }
                            announce(player);
                        }));
        int max = (int) Math.max(1, maxRank.getAsDouble());
        ctx.get(RuneRegistry.class)
                .register(Rune.active(
                        new RuneItem(ID, Rarity.EPIC, Material.PAPER, ID),
                        effect.with(base.getAsDouble(), perRank.getAsDouble(), max),
                        Set.of(Fit.HOE),
                        null,
                        RankValues.of(cooldown.getAsDouble(), cooldownPerRank.getAsDouble(), max)));
    }

    /** The crops around {@code centre} that can grow now: a disc of {@code radius}, {@code height} blocks up and down. */
    public static List<Block> scan(
            Block centre, int radius, int height, int maxBlocks, int maxStack, CustomBlocks custom) {
        List<Block> crops = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                for (int dy = -height; dy <= height; dy++) {
                    Block block = centre.getRelative(dx, dy, dz);
                    if (canGrow(block, maxStack, custom)) {
                        crops.add(block);
                        if (crops.size() >= maxBlocks) {
                            return crops;
                        }
                    }
                }
            }
        }
        return crops;
    }

    /** An age crop below its last stage, or the top of a cane or cactus stack that is under {@code maxStack} blocks tall. */
    static boolean canGrow(Block block, int maxStack, CustomBlocks custom) {
        Material type = block.getType();
        if (FarmingCrops.AGE_CROPS.contains(type)) {
            // Custom crops (golden carrot) cannot be boosted: skip them (docs/jobs/farming.md, ADR 0006).
            if (custom.at(block).filter(CustomBlock::isCrop).isPresent()) {
                return false;
            }
            return block.getBlockData() instanceof Ageable age && age.getAge() < age.getMaximumAge();
        }
        if (type == Material.SUGAR_CANE || type == Material.CACTUS) {
            Block above = block.getRelative(BlockFace.UP);
            return above.getType().isAir() && stackHeight(block, type) < maxStack && roomAbove(above, type);
        }
        return false;
    }

    private static int stackHeight(Block top, Material type) {
        int height = 1;
        Block below = top.getRelative(BlockFace.DOWN);
        while (below.getType() == type) {
            height++;
            below = below.getRelative(BlockFace.DOWN);
        }
        return height;
    }

    /** A cactus will not grow next to a solid block (vanilla rule). */
    private static boolean roomAbove(Block above, Material type) {
        if (type != Material.CACTUS) {
            return true;
        }
        for (BlockFace side : SIDES) {
            if (above.getRelative(side).getType().isSolid()) {
                return false;
            }
        }
        return true;
    }

    /** One stage for an age crop, one block for cane and cactus. The result is tagged like bone meal. */
    public static void grow(BlockTracker tracker, Block block) {
        Material type = block.getType();
        if (type == Material.SUGAR_CANE || type == Material.CACTUS) {
            Block above = block.getRelative(BlockFace.UP);
            above.setType(type);
            CropGrowth.markBoosted(tracker, above);
            return;
        }
        if (block.getBlockData() instanceof Ageable age && age.getAge() < age.getMaximumAge()) {
            age.setAge(age.getAge() + 1);
            block.setBlockData(age);
            CropGrowth.markBoosted(tracker, block);
        }
    }

    private static void announce(Player player) {
        var world = player.getWorld();
        var at = player.getLocation();
        world.playSound(at, Sound.ITEM_BONE_MEAL_USE, 1f, 1f);
        world.spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 1, 0), 30, 2, 0.5, 2, 0);
    }
}

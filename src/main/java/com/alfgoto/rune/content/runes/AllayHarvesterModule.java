package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.planting.Replanter;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Allay Harvester (docs/allay.md, D35), Rare, hoe. One trip = one mature crop. It is harvested through
 * {@link BlockBreaker} with {@link BlockBreaker.Options#ALLAY} (Job XP, Mastery, the hoe's passive break effects, e.g.
 * area harvest, Fortune; no durability), then replanted with a seed from the player's inventory ({@link Replanter};
 * none = no replant). The trips: {@link AllayGather}. Numbers: config {@code runes.allay_harvester}.
 */
@AutoService(RuneModule.class)
public final class AllayHarvesterModule implements RuneModule {

    static final String ID = "allay_harvester";

    /** How many ticks the replant waits for the break (it may be deferred by the shared per-tick budget). */
    private static final int REPLANT_TRIES = 40;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                AllayModule.class,
                HeartbeatModule.class,
                BlockBreakerModule.class,
                CustomBlocksModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        CustomBlocks customBlocks = ctx.get(CustomBlocks.class);
        Plugin plugin = ctx.plugin();
        AllayGather.register(ctx, ID, Fit.HOE, CoreJobs.FARMING, Material.IRON_HOE, new AllayGather.Work() {
            @Override
            public boolean canUse(ItemStack tool) {
                return breaker.usable(tool);
            }

            /** A mature age crop with a seed to replant (never a young one, a berry bush or a Custom Block crop). */
            @Override
            public boolean isTarget(Block block, ItemStack tool, Block feet) {
                return FarmingCrops.SEEDS.containsKey(block.getType())
                        && AreaHarvest.isMature(block)
                        && customBlocks.at(block).isEmpty();
            }

            @Override
            public void act(Player player, Block target, int toolSlot) {
                harvest(plugin, breaker, player, target, toolSlot);
            }
        });
    }

    private static void harvest(Plugin plugin, BlockBreaker breaker, Player player, Block crop, int toolSlot) {
        // Same data (cocoa keeps its facing), back to age 0.
        Ageable young = (Ageable) crop.getBlockData();
        young.setAge(0);
        // The seed is paid BEFORE the break, so the harvest's own seeds never pay for the replant.
        // None in the inventory = no replant.
        Material seed = FarmingCrops.SEEDS.get(crop.getType());
        boolean paid = Replanter.take(player, seed);
        // Tagged ALLAY: the hoe's passive break effects start from this crop, as if the player harvested it.
        // Their blocks stay the Allay's (BlockBreaker). Active Runes never fire.
        breaker.breakAll(player, List.of(crop), BlockBreaker.Options.ALLAY, toolSlot);
        if (paid) {
            // The break may be deferred by the shared per-tick budget: replant only once the crop is gone,
            // checking each tick. Not planted (spot taken, tries over) = the seed is refunded.
            replantWhenGone(plugin, player, crop, young, seed, REPLANT_TRIES);
        }
    }

    private static void replantWhenGone(
            Plugin plugin, Player player, Block crop, Ageable young, Material seed, int triesLeft) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (crop.getType().isAir()) {
                if (!Replanter.plantPaid(crop, young)) {
                    Replanter.refund(player, seed);
                }
            } else if (triesLeft > 1) {
                replantWhenGone(plugin, player, crop, young, seed, triesLeft - 1);
            } else {
                Replanter.refund(player, seed);
            }
        });
    }
}

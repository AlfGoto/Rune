package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Allay Gardener (docs/allay.md, D35), Rare, hoe. One trip = one young crop grown one stage, as if bone-mealed
 * ({@link BloomModule#grow}: tagged {@code grown-bonemeal}, so its Harvest gives x0.25 XP, D37).
 * The trips: {@link AllayGather}. Numbers: config {@code runes.allay_gardener}.
 */
@AutoService(RuneModule.class)
public final class AllayGardenerModule implements RuneModule {

    static final String ID = "allay_gardener";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                AllayModule.class,
                HeartbeatModule.class,
                BlockTrackingModule.class,
                CustomBlocksModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        BlockTracker tracker = ctx.get(BlockTracker.class);
        CustomBlocks customBlocks = ctx.get(CustomBlocks.class);
        AllayGather.register(ctx, ID, Fit.HOE, CoreJobs.FARMING, Material.BONE_MEAL, new AllayGather.Work() {
            /** An age crop below its last stage (never a berry bush or a Custom Block crop). */
            @Override
            public boolean isTarget(Block block, ItemStack tool, Block feet) {
                return block.getType() != Material.SWEET_BERRY_BUSH
                        && FarmingCrops.AGE_CROPS.contains(block.getType())
                        && BloomModule.canGrow(block, 0, customBlocks);
            }

            @Override
            public void act(Player player, Block target, int toolSlot) {
                BloomModule.grow(tracker, target);
            }
        });
    }
}

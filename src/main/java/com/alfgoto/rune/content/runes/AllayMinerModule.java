package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Allay Miner (docs/allay.md, D35), Rare, pickaxe. One trip = one ore: the nearest exposed natural ore. It is broken
 * through {@link BlockBreaker} with {@link BlockBreaker.Options#ALLAY}: the player's XP, Cache and Mastery, the
 * pickaxe's passive break effects (Veinminer, Fortune, Smelt), Finds x0.25, no durability.
 * The trips: {@link AllayGather}. Numbers: config {@code runes.allay_miner}.
 */
@AutoService(RuneModule.class)
public final class AllayMinerModule implements RuneModule {

    static final String ID = "allay_miner";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                AllayModule.class,
                HeartbeatModule.class,
                BlockBreakerModule.class,
                BlockTrackingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        AllayGather.register(ctx, ID, Fit.PICKAXE, CoreJobs.MINING, Material.IRON_PICKAXE, new AllayGather.Work() {
            @Override
            public boolean canUse(ItemStack tool) {
                return breaker.usable(tool);
            }

            /** An ore that is natural (never placed, grown or fluid-made), that the tool mines and that touches air. */
            @Override
            public boolean isTarget(Block block, ItemStack tool, Block feet) {
                return StoneFamily.isOre(block)
                        && tracker.tags(block).isEmpty()
                        && AllayGather.touchesAir(block)
                        && block.isPreferredTool(tool);
            }

            @Override
            public Location spot(Block target) {
                return AllayGather.besideOrIn(target);
            }

            @Override
            public void act(Player player, Block target, int toolSlot) {
                // Tagged ALLAY: the pickaxe's passive break effects start from this ore, as if the player mined it.
                // Their blocks stay the Allay's (BlockBreaker). Active Runes never fire (no click).
                breaker.breakAll(player, List.of(target), BlockBreaker.Options.ALLAY, toolSlot);
            }
        });
    }
}

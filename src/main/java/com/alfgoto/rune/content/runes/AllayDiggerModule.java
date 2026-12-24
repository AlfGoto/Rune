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
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Allay Digger (docs/allay.md, D35), Rare, shovel. One trip = one block: the nearest exposed natural shovel block,
 * never the one the player stands on. It is dug through {@link BlockBreaker} with {@link BlockBreaker.Options#ALLAY}:
 * the player's XP, Cache and Mastery, the shovel's passive break effects (area digging), Finds x0.25, no durability.
 * The trips: {@link AllayGather}. Numbers: config {@code runes.allay_digger}.
 */
@AutoService(RuneModule.class)
public final class AllayDiggerModule implements RuneModule {

    static final String ID = "allay_digger";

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
        AllayGather.register(ctx, ID, Fit.SHOVEL, CoreJobs.EXCAVATION, Material.IRON_SHOVEL, new AllayGather.Work() {
            @Override
            public boolean canUse(ItemStack tool) {
                return breaker.usable(tool);
            }

            /** A shovel block that is natural (never placed, grown or fluid-made) and touches air. */
            @Override
            public boolean isTarget(Block block, ItemStack tool, Block feet) {
                return Tag.MINEABLE_SHOVEL.isTagged(block.getType())
                        // The Allay must not dig the floor out from under the player.
                        && !block.equals(feet.getRelative(BlockFace.DOWN))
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
                // Tagged ALLAY: the shovel's passive break effects start from this block, as if the player dug it.
                // Their blocks stay the Allay's (BlockBreaker). Active Runes never fire (no click).
                breaker.breakAll(player, List.of(target), BlockBreaker.Options.ALLAY, toolSlot);
            }
        });
    }
}

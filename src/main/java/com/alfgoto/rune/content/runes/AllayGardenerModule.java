package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Allay Gardener (docs/allay.md, D35), Rare, hoe. One trip = one young crop grown one stage, as if bone-mealed
 * ({@link BloomModule#grow}: tagged {@code grown-bonemeal}, so its Harvest gives x0.25 XP, D37). The Rank sets the
 * cooldown (5 / 4 / 3 / 2 / 1 s). Numbers: config {@code runes.allay_gardener}.
 */
@AutoService(RuneModule.class)
public final class AllayGardenerModule implements RuneModule {

    static final String ID = "allay_gardener";

    /** How often the beat checks whether the Rank's cooldown is over (4 ticks = 0.2 s). */
    private static final int CHECK_TICKS = 4;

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
        var config = ctx.config();
        var interval = config.runeNumber(ID, "interval-seconds");
        var step = config.runeNumber(ID, "interval-step-seconds");
        var min = config.runeNumber(ID, "min-interval-seconds");
        var radius = config.runeNumber(ID, "radius");
        var scanCap = config.runeNumber(ID, "scan-cap");
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model: the Allay Rune look is a design ticket (docs/allay.md).
                .model("ore_sense")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.HOE))
                .job(CoreJobs.FARMING)
                .look(RuneLook.ALLAY)
                .require("interval-seconds", "interval-step-seconds", "min-interval-seconds", "radius", "scan-cap")
                .describe("seconds", rank -> AllayTrips.intervalSeconds(
                        rank, interval.getAsDouble(), step.getAsDouble(), min.getAsDouble()))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        double base = interval.getAsDouble();
        double stepSeconds = step.getAsDouble();
        double minSeconds = min.getAsDouble();
        CooldownService cooldowns = ctx.get(CooldownService.class);
        AllayService allay = ctx.get(AllayService.class);
        allay.registerHeld(ID, Material.BONE_MEAL);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        CustomBlocks customBlocks = ctx.get(CustomBlocks.class);
        int rad = (int) radius.getAsDouble();
        int cap = (int) scanCap.getAsDouble();
        ctx.get(Heartbeat.class).every(CHECK_TICKS, (player, effects) -> {
            int rank = (int) Stacking.total(ID, effects.tool(player));
            if (rank <= 0 || cooldowns.remaining(player.getUniqueId(), ID) > 0) {
                return;
            }
            if (beat(player, effects, allay, tracker, customBlocks, rad, cap)) {
                cooldowns.start(player, ID, AllayTrips.intervalSeconds(rank, base, stepSeconds, minSeconds));
            }
        });
    }

    /**
     * One trip for one crop. True when a scan ran (the Allay left, or no crop was found): the cooldown starts.
     * False when nothing was scanned (no Allay, Allay busy): retry at the next check.
     */
    private static boolean beat(
            Player player,
            ActiveEffects effects,
            AllayService allay,
            BlockTracker tracker,
            CustomBlocks customBlocks,
            int radius,
            int cap) {
        if (allay.allayOf(player).isEmpty() || allay.busy(player)) {
            return false;
        }
        Block center = player.getLocation().getBlock();
        List<Block> candidates = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.sphere(radius, cap)) {
            Block block = offset.of(center);
            if (isTarget(block, customBlocks)) {
                candidates.add(block);
            }
        }
        Optional<Block> picked = AllayTrips.nearest(candidates, block -> AllayTrips.distanceSquared(block, center));
        if (picked.isEmpty()) {
            // Nothing to grow: still a full scan, so the cooldown starts (no scan every check).
            return true;
        }
        Block crop = picked.get();
        Location spot = crop.getLocation().add(0.5, 1.0, 0.5);
        return allay.send(player, spot, Material.BONE_MEAL, () -> {
            // The player may have dropped the hoe during the flight: the Rune must still be on a hotbar tool.
            if (Stacking.total(ID, effects.tool(player)) <= 0 || !isTarget(crop, customBlocks)) {
                return;
            }
            BloomModule.grow(tracker, crop);
            EffectUsedEvent.fire(player, ID, spot, List.of(crop), 0);
        });
    }

    /** An age crop below its last stage (never a berry bush or a Custom Block crop). */
    private static boolean isTarget(Block block, CustomBlocks customBlocks) {
        return block.getType() != Material.SWEET_BERRY_BUSH
                && FarmingCrops.AGE_CROPS.contains(block.getType())
                && BloomModule.canGrow(block, 0, customBlocks);
    }
}

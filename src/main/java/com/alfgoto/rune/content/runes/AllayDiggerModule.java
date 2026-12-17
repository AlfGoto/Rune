package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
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
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Allay Digger (docs/allay.md, D35), Rare, shovel. One trip = one block: the nearest exposed natural shovel block
 * (touching air) within {@code radius} blocks of the player. The Rank sets the cooldown (5 / 4 / 3 / 2 / 1 s). It
 * flies there ({@link AllayService#send}), digs the block through {@link BlockBreaker} with
 * {@link BlockBreaker.Options#ALLAY} (the player's XP, Cache, Mastery and the shovel's passive break effects, e.g.
 * area digging; Finds x0.25; no durability; harvest check) and flies back. Same shape as Allay Miner.
 * Numbers: config {@code runes.allay_digger}.
 */
@AutoService(RuneModule.class)
public final class AllayDiggerModule implements RuneModule {

    static final String ID = "allay_digger";

    /** How often the beat checks whether the Rank's cooldown is over (4 ticks = 0.2 s). */
    private static final int CHECK_TICKS = 4;

    private static final BlockFace[] FACES = {
        BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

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
        var config = ctx.config();
        var interval = config.runeNumber(ID, "interval-seconds");
        var step = config.runeNumber(ID, "interval-step-seconds");
        var min = config.runeNumber(ID, "min-interval-seconds");
        var radius = config.runeNumber(ID, "radius");
        var scanCap = config.runeNumber(ID, "scan-cap");
        var slice = config.runeNumber(ID, "slice-size");
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model like Harvester and Forester: the Allay Rune look is a design ticket.
                .model("ore_sense")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.SHOVEL))
                .job(CoreJobs.EXCAVATION)
                .look(RuneLook.ALLAY)
                .require("interval-seconds", "interval-step-seconds", "min-interval-seconds", "radius", "scan-cap", "slice-size")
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
        allay.registerHeld(ID, Material.IRON_SHOVEL);
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        int rad = (int) radius.getAsDouble();
        int cap = (int) scanCap.getAsDouble();
        int sliceSize = (int) slice.getAsDouble();
        Map<UUID, Scan> scans = new HashMap<>();
        // The cooldown is the Rank's interval (D35); the beat only checks often whether it is over.
        ctx.get(Heartbeat.class).every(CHECK_TICKS, (player, effects) -> {
            var held = effects.allayTool(player, ID);
            int rank = held.isEmpty() ? 0 : (int) Stacking.total(ID, held.get().sources());
            if (rank <= 0) {
                scans.remove(player.getUniqueId());
                return;
            }
            if (cooldowns.remaining(player.getUniqueId(), ID) > 0) {
                return;
            }
            if (beat(player, effects, allay, breaker, tracker, scans, rad, cap, sliceSize)) {
                cooldowns.start(player, ID, AllayTrips.intervalSeconds(rank, base, stepSeconds, minSeconds));
            }
        });
    }

    /**
     * One trip for one block. True when a scan ran (the Allay left, or no block was found): the cooldown starts.
     * False when nothing was scanned (no tool, no Allay, Allay busy): retry at the next check.
     */
    private static boolean beat(
            Player player,
            ActiveEffects effects,
            AllayService allay,
            BlockBreaker breaker,
            BlockTracker tracker,
            Map<UUID, Scan> scans,
            int radius,
            int cap,
            int sliceSize) {
        var from = effects.allayTool(player, ID);
        if (from.isEmpty() || allay.allayOf(player).isEmpty() || allay.busy(player)) {
            scans.remove(player.getUniqueId());
            return false;
        }
        int slot = from.get().slot();
        ItemStack tool = player.getInventory().getItem(slot);
        if (!breaker.usable(tool)) {
            scans.remove(player.getUniqueId());
            return false;
        }
        // Spread over ticks (D43): one slice of the sphere per check, the trip starts when the scan is done.
        Scan scan = scans.computeIfAbsent(player.getUniqueId(), id -> {
            Block at = player.getLocation().getBlock();
            return new Scan(at, Shapes.sphere(radius, cap));
        });
        Block center = scan.center;
        Block underFeet = center.getRelative(BlockFace.DOWN);
        var world = center.getWorld();
        int to = Math.min(scan.cursor + sliceSize, scan.offsets.size());
        for (int i = scan.cursor; i < to; i++) {
            Block block = scan.offsets.get(i).of(center);
            // Never load a chunk just to look at it (same check as OreScan.findSlice).
            if (!world.isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) {
                continue;
            }
            // Never the block you stand on: the Allay must not dig the floor out from under you.
            if (!block.equals(underFeet) && isTarget(block, tracker) && block.isPreferredTool(tool)) {
                scan.candidates.add(block);
            }
        }
        scan.cursor = to;
        if (to < scan.offsets.size()) {
            return false;
        }
        scans.remove(player.getUniqueId());
        Optional<Block> picked =
                AllayTrips.nearest(scan.candidates, block -> AllayTrips.distanceSquared(block, center));
        if (picked.isEmpty()) {
            // Nothing found: still a full scan, so the cooldown starts (no scan every check).
            return true;
        }
        Block target = picked.get();
        Location spot = airNextTo(target);
        return allay.send(player, spot, Material.IRON_SHOVEL, () -> {
            // The player may have moved tools during the flight: pick the best hotbar tool again.
            var now = effects.allayTool(player, ID);
            if (now.isEmpty() || !breaker.usable(player.getInventory().getItem(now.get().slot()))) {
                return;
            }
            int useSlot = now.get().slot();
            // The world may have changed during the flight: check again.
            // The player may have walked onto the target: never dig the floor under them.
            if (target.equals(player.getLocation().getBlock().getRelative(BlockFace.DOWN))
                    || !isTarget(target, tracker)) {
                return;
            }
            EffectUsedEvent.fire(player, ID, spot, List.of(target), 0);
            // Tagged ALLAY: the shovel's passive break effects start from this block (area digging...), as if the
            // player dug it. Their blocks stay the Allay's (BlockBreaker). Active Runes never fire (no click).
            breaker.breakAll(player, List.of(target), BlockBreaker.Options.ALLAY, useSlot);
        });
    }

    /** One player's scan: the sphere offsets around where they stood at the start, walked slice by slice. */
    private static final class Scan {
        final Block center;
        final List<Shapes.Offset> offsets;
        final List<Block> candidates = new ArrayList<>();
        int cursor;

        Scan(Block center, List<Shapes.Offset> offsets) {
            this.center = center;
            this.offsets = offsets;
        }
    }

    /** A shovel block that is natural (never placed, grown or fluid-made), breakable and touches air. */
    private static boolean isTarget(Block block, BlockTracker tracker) {
        return Tag.MINEABLE_SHOVEL.isTagged(block.getType())
                && tracker.tags(block).isEmpty()
                && touchesAir(block);
    }

    private static boolean touchesAir(Block block) {
        for (BlockFace face : FACES) {
            Block next = block.getRelative(face);
            if (next.getWorld().isChunkLoaded(next.getX() >> 4, next.getZ() >> 4) && next.getType().isAir()) {
                return true;
            }
        }
        return false;
    }

    private static Location airNextTo(Block target) {
        for (BlockFace face : FACES) {
            Block next = target.getRelative(face);
            if (next.getWorld().isChunkLoaded(next.getX() >> 4, next.getZ() >> 4) && next.getType().isAir()) {
                return next.getLocation().add(0.5, 0.5, 0.5);
            }
        }
        return target.getLocation().add(0.5, 0.5, 0.5);
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.detection.OreRevealEvent;
import com.alfgoto.rune.gameplay.detection.OreScan;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

/**
 * Allay Prospector (docs/allay.md, D35), Rare, pickaxe. Every {@code interval-ticks} (while the pickaxe is held) the
 * Allay scans a sphere of {@code radius} blocks (the Rank sets it) for natural ores, outlines the nearest
 * {@code max-ores} through walls for you only ({@link OreRevealEvent}, drawn by Block Reveal), and flies to the
 * nearest one it can reach. It breaks nothing. Numbers: config {@code runes.allay_prospector}.
 */
@AutoService(RuneModule.class)
public final class AllayProspectorModule implements RuneModule {

    static final String ID = "allay_prospector";
    /** Heartbeat phase: keeps the scan off the tick of other work. */
    private static final int PHASE = 7;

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
                BlockTrackingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var radius = config.runeNumber(ID, "radius");
        var step = config.runeNumber(ID, "radius-step");
        var interval = config.runeNumber(ID, "interval-ticks");
        var seconds = config.runeNumber(ID, "seconds");
        var maxOres = config.runeNumber(ID, "max-ores");
        var scanCap = config.runeNumber(ID, "scan-cap");
        var slice = config.runeNumber(ID, "slice-size");
        var sliceInterval = config.runeNumber(ID, "slice-ticks");
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder logo: the Allay Rune look is a design ticket (docs/allay.md).
                .model("allay_prospector")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.PICKAXE))
                .job(CoreJobs.MINING)
                .look(RuneLook.ALLAY)
                .require("radius", "radius-step", "interval-ticks", "seconds", "max-ores", "scan-cap", "slice-size", "slice-ticks")
                .describe("radius", rank -> AllayProspectorPicks.radius(rank, radius.getAsDouble(), step.getAsDouble()))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        double baseRadius = radius.getAsDouble();
        double radiusStep = step.getAsDouble();
        int outlineTicks = (int) (seconds.getAsDouble() * 20);
        int max = (int) maxOres.getAsDouble();
        int cap = (int) scanCap.getAsDouble();
        AllayService allay = ctx.get(AllayService.class);
        allay.registerHeld(ID, Material.IRON_PICKAXE);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        int sliceTicks = (int) sliceInterval.getAsDouble();
        int sliceSize = (int) slice.getAsDouble();
        int waitTicks = (int) interval.getAsDouble();
        Map<UUID, Scan> scans = new HashMap<>();
        // Spread over ticks (D43): every slice-ticks we check slice-size offsets, then outline and fly at the end.
        ctx.get(Heartbeat.class).every(sliceTicks, PHASE, (player, effects) -> {
            int rank = (int) Stacking.total(ID, effects.tool(player));
            if (rank <= 0 || allay.allayOf(player).isEmpty()) {
                scans.remove(player.getUniqueId());
                return;
            }
            Scan scan = scans.computeIfAbsent(player.getUniqueId(), id -> new Scan(waitTicks));
            if (scan.offsets == null) {
                scan.wait -= sliceTicks;
                if (scan.wait > 0) {
                    return;
                }
                int rad = AllayProspectorPicks.radius(rank, baseRadius, radiusStep);
                scan.center = player.getLocation().getBlock();
                scan.offsets = Shapes.sphere(rad, cap);
                scan.cursor = 0;
                scan.ores = new ArrayList<>();
            }
            int to = scan.cursor + sliceSize;
            OreScan.findSlice(scan.center, scan.offsets, scan.cursor, to, block -> tracker.tags(block).isEmpty(), scan.ores);
            scan.cursor = to;
            if (scan.cursor < scan.offsets.size()) {
                return;
            }
            Block center = scan.center;
            List<Block> shown = AllayProspectorPicks.nearest(scan.ores, max, block -> distanceSquared(block, center));
            scan.offsets = null;
            scan.ores = null;
            scan.wait = waitTicks;
            if (shown.isEmpty()) {
                return;
            }
            // Block Reveal draws it (Visuals): only this player sees the outlines. A new scan pushes the end back.
            player.getServer().getPluginManager().callEvent(new OreRevealEvent(player, shown, outlineTicks));
            fly(player, allay, shown);
        });
    }

    /** One player's scan: waits, then walks the sphere offsets slice by slice. */
    private static final class Scan {
        int wait;
        Block center;
        List<Shapes.Offset> offsets;
        int cursor;
        List<Block> ores;

        Scan(int wait) {
            this.wait = wait;
        }
    }

    /** Sends the Allay to the nearest outlined ore that has air next to it (it breaks nothing). */
    private static void fly(Player player, AllayService allay, List<Block> shown) {
        if (allay.busy(player)) {
            return;
        }
        for (Block ore : shown) {
            Location spot = airNextTo(ore);
            if (spot == null) {
                continue;
            }
            allay.send(player, spot, Material.IRON_PICKAXE, () ->
                    EffectUsedEvent.fire(player, ID, spot, List.of(ore), 0));
            return;
        }
    }

    private static Location airNextTo(Block ore) {
        for (BlockFace face : FACES) {
            Block next = ore.getRelative(face);
            // Never load a chunk just to look at it (same check as OreScan.findSlice).
            if (next.getWorld().isChunkLoaded(next.getX() >> 4, next.getZ() >> 4) && next.getType().isAir()) {
                return next.getLocation().add(0.5, 0.5, 0.5);
            }
        }
        return null;
    }

    private static int distanceSquared(Block a, Block b) {
        int x = a.getX() - b.getX();
        int y = a.getY() - b.getY();
        int z = a.getZ() - b.getZ();
        return x * x + y * y + z * z;
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The Allay Runes that do one block per trip (docs/services/allay-gather.md): Miner, Digger, Harvester, Gardener.
 * The Allay flies to the nearest target around the player, acts there and flies back. The Rank sets the cooldown.
 * Each Rune only gives its {@link Work}: which blocks, and what to do with one.
 *
 * <p>The tool with the Rune can be anywhere in the hotbar or the offhand (D34, D35).
 */
final class AllayGather {

    /** How often the beat checks whether the cooldown is over (4 ticks = 0.2 s). */
    private static final int CHECK_TICKS = 4;

    private static final BlockFace[] FACES = {
        BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    /** What one Rune does. */
    interface Work {

        /**
         * True when the Allay may take {@code block}. Asked during the scan, and again when it arrives (the world may
         * have changed during the flight). Its chunk is loaded.
         *
         * @param tool the tool with the Rune
         * @param feet the block the player's feet are in
         */
        boolean isTarget(Block block, ItemStack tool, Block feet);

        /**
         * False when the Allay can't work with this tool (a Broken one). Asked once per beat and on arrival, not for
         * each block: reading the item is slow.
         */
        default boolean canUse(ItemStack tool) {
            return true;
        }

        /** Where the Allay flies to: above the block (a crop). */
        default Location spot(Block target) {
            return target.getLocation().add(0.5, 1.0, 0.5);
        }

        /** Does the work on the block. {@code toolSlot} = the inventory slot of the tool with the Rune. */
        void act(Player player, Block target, int toolSlot);
    }

    private final String id;
    private final Material held;
    private final Work work;
    private final AllayService allay;
    private final int radius;
    private final int cap;
    private final int slice;
    private final Map<UUID, Scan> scans = new HashMap<>();

    private AllayGather(
            String id, Material held, Work work, AllayService allay, int radius, int cap, int slice) {
        this.id = id;
        this.held = held;
        this.work = work;
        this.allay = allay;
        this.radius = radius;
        this.cap = cap;
        this.slice = Math.max(1, slice);
    }

    /**
     * Registers the Rune (Rare, one tool, numbers in {@code runes.<id>}) and starts its beat.
     *
     * @param held what the Allay holds, display only
     */
    static void register(RuneContext ctx, String id, Fit tool, Job job, Material held, Work work) {
        var config = ctx.config();
        var interval = config.runeNumber(id, "interval-seconds");
        var step = config.runeNumber(id, "interval-step-seconds");
        var min = config.runeNumber(id, "min-interval-seconds");
        var radius = config.runeNumber(id, "radius");
        var cap = config.runeNumber(id, "scan-cap");
        var slice = config.runeNumber(id, "slice-size");
        var registered = RuneSpec.configured(ctx, id)
                .model(id)
                .rarity(Rarity.RARE)
                .fits(Set.of(tool))
                .job(job)
                .look(RuneLook.ALLAY)
                .require("interval-seconds", "interval-step-seconds", "min-interval-seconds", "radius", "scan-cap",
                        "slice-size")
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
        allay.registerHeld(id, held);
        AllayGather gather = new AllayGather(id, held, work, allay,
                (int) radius.getAsDouble(), (int) cap.getAsDouble(), (int) slice.getAsDouble());
        // The cooldown is the Rank's interval (D35); the beat only checks often whether it is over.
        ctx.get(Heartbeat.class).every(CHECK_TICKS, (player, effects) -> {
            var withRune = effects.allayTool(player, id);
            int rank = withRune.isEmpty() ? 0 : (int) Stacking.total(id, withRune.get().sources());
            if (rank <= 0) {
                gather.scans.remove(player.getUniqueId());
                return;
            }
            if (cooldowns.remaining(player.getUniqueId(), id) > 0) {
                return;
            }
            if (gather.beat(player, effects, withRune.get().slot())) {
                cooldowns.start(player, id, allay.faster(player,
                        AllayTrips.intervalSeconds(rank, base, stepSeconds, minSeconds)));
            }
        });
    }

    /**
     * One beat of the search. True when a scan ended (the Allay left, or no target was found): the cooldown starts.
     * False when the scan goes on, or nothing can be scanned (no Allay, Allay busy): again at the next check.
     */
    private boolean beat(Player player, ActiveEffects effects, int toolSlot) {
        UUID playerId = player.getUniqueId();
        ItemStack tool = player.getInventory().getItem(toolSlot);
        if (tool == null || !work.canUse(tool) || allay.allayOf(player).isEmpty() || allay.busy(player)) {
            scans.remove(playerId);
            return false;
        }
        Scan scan = scans.computeIfAbsent(
                playerId, key -> new Scan(player.getLocation().getBlock(), Shapes.sphere(radius, cap)));
        if (!scan.advance(tool)) {
            return false;
        }
        scans.remove(playerId);
        Optional<Block> picked =
                AllayTrips.nearest(scan.candidates, block -> AllayTrips.distanceSquared(block, scan.center));
        if (picked.isEmpty()) {
            // Nothing found: still a full scan, so the cooldown starts (no scan every check).
            return true;
        }
        Block target = picked.get();
        Location spot = work.spot(target);
        return allay.send(player, spot, held, () -> arrive(player, effects, target, spot));
    }

    private void arrive(Player player, ActiveEffects effects, Block target, Location spot) {
        // The player may have moved tools during the flight: pick the best hotbar tool again.
        var now = effects.allayTool(player, id);
        if (now.isEmpty()) {
            return;
        }
        ItemStack tool = player.getInventory().getItem(now.get().slot());
        if (tool == null || !work.canUse(tool) || !work.isTarget(target, tool, player.getLocation().getBlock())) {
            return;
        }
        EffectUsedEvent.fire(player, id, spot, List.of(target), 0);
        work.act(player, target, now.get().slot());
    }

    /** One player's scan: the sphere around where they stood at the start, walked slice by slice (D43). */
    private final class Scan {
        final Block center;
        final List<Shapes.Offset> offsets;
        final List<Block> candidates = new ArrayList<>();
        int cursor;

        Scan(Block center, List<Shapes.Offset> offsets) {
            this.center = center;
            this.offsets = offsets;
        }

        /** Checks one more slice. True when the whole sphere was seen. */
        boolean advance(ItemStack tool) {
            int to = Math.min(cursor + slice, offsets.size());
            for (; cursor < to; cursor++) {
                Block block = offsets.get(cursor).of(center);
                // Never load a chunk just to look at it (same check as OreScan.findSlice).
                if (isLoaded(block) && work.isTarget(block, tool, center)) {
                    candidates.add(block);
                }
            }
            return cursor >= offsets.size();
        }
    }

    /** The middle of an air block that touches {@code target}, for a block the Allay reaches from its side. */
    static Location besideOrIn(Block target) {
        return airNextTo(target).orElse(target).getLocation().add(0.5, 0.5, 0.5);
    }

    static boolean touchesAir(Block block) {
        return airNextTo(block).isPresent();
    }

    private static Optional<Block> airNextTo(Block block) {
        for (BlockFace face : FACES) {
            Block next = block.getRelative(face);
            if (isLoaded(next) && next.getType().isAir()) {
                return Optional.of(next);
            }
        }
        return Optional.empty();
    }

    private static boolean isLoaded(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4);
    }
}

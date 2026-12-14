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
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Allay Miner (docs/allay.md, D35), Rare, pickaxe. One trip = one ore: the nearest exposed natural ore (touching
 * air) within {@code radius} blocks of the player. The Rank sets the cooldown (5 / 4 / 3 / 2 / 1 s). It flies there
 * ({@link AllayService#send}), breaks the ore through {@link BlockBreaker} with {@link BlockBreaker.Options#ALLAY}
 * (the player's XP, Cache, Mastery and the pickaxe's passive break effects, e.g. Veinminer, Fortune, Smelt; Finds
 * x0.25; no durability; harvest check) and flies back.
 * Numbers: config {@code runes.allay_miner}.
 */
@AutoService(RuneModule.class)
public final class AllayMinerModule implements RuneModule {

    static final String ID = "allay_miner";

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
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model: the Allay Rune look is a design ticket (docs/allay.md).
                .model("allay_miner")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.PICKAXE))
                .job(CoreJobs.MINING)
                .look(RuneLook.ALLAY)
                .require("interval-seconds", "interval-step-seconds", "min-interval-seconds", "radius", "scan-cap")
                .describe("seconds", rank -> AllayMinerPicks.intervalSeconds(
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
        allay.registerHeld(ID, Material.IRON_PICKAXE);
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        int rad = (int) radius.getAsDouble();
        int cap = (int) scanCap.getAsDouble();
        // The cooldown is the Rank's interval (D35); the beat only checks often whether it is over.
        ctx.get(Heartbeat.class).every(CHECK_TICKS, (player, effects) -> {
            var held = effects.allayTool(player, ID);
            int rank = held.isEmpty() ? 0 : (int) Stacking.total(ID, held.get().sources());
            if (rank <= 0 || cooldowns.remaining(player.getUniqueId(), ID) > 0) {
                return;
            }
            if (beat(player, effects, allay, breaker, tracker, rad, cap)) {
                cooldowns.start(player, ID, AllayMinerPicks.intervalSeconds(rank, base, stepSeconds, minSeconds));
            }
        });
    }

    /**
     * One trip for one ore. True when a scan ran (the Allay left, or no ore was found): the cooldown starts.
     * False when nothing was scanned (no tool, no Allay, Allay busy): retry at the next check.
     */
    private static boolean beat(
            Player player,
            ActiveEffects effects,
            AllayService allay,
            BlockBreaker breaker,
            BlockTracker tracker,
            int radius,
            int cap) {
        var from = effects.allayTool(player, ID);
        if (from.isEmpty() || allay.allayOf(player).isEmpty() || allay.busy(player)) {
            return false;
        }
        int slot = from.get().slot();
        ItemStack tool = player.getInventory().getItem(slot);
        if (!breaker.usable(tool)) {
            return false;
        }
        Block center = player.getLocation().getBlock();
        List<Block> candidates = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.sphere(radius, cap)) {
            Block block = offset.of(center);
            if (isTarget(block, tracker) && block.isPreferredTool(tool)) {
                candidates.add(block);
            }
        }
        Optional<Block> picked = AllayMinerPicks.nearest(candidates, block -> distanceSquared(block, center));
        if (picked.isEmpty()) {
            // Nothing found: still a full scan, so the cooldown starts (no scan every check).
            return true;
        }
        Block ore = picked.get();
        Location spot = airNextTo(ore);
        return allay.send(player, spot, Material.IRON_PICKAXE, () -> {
            // The player may have moved tools during the flight: pick the best hotbar tool again.
            var now = effects.allayTool(player, ID);
            if (now.isEmpty() || !breaker.usable(player.getInventory().getItem(now.get().slot()))) {
                return;
            }
            int useSlot = now.get().slot();
            // The world may have changed during the flight: check again.
            if (!isTarget(ore, tracker)) {
                return;
            }
            EffectUsedEvent.fire(player, ID, spot, List.of(ore), 0);
            // Tagged ALLAY: the pickaxe's passive break effects start from this ore (Veinminer, Blast...), as if the
            // player mined it. Their blocks stay the Allay's (BlockBreaker). Active Runes never fire (no click).
            breaker.breakAll(player, List.of(ore), BlockBreaker.Options.ALLAY, useSlot);
        });
    }

    /** An ore that is natural (never placed, grown or fluid-made) and touches air. */
    private static boolean isTarget(Block block, BlockTracker tracker) {
        return StoneFamily.isOre(block) && tracker.tags(block).isEmpty() && touchesAir(block);
    }

    private static boolean touchesAir(Block block) {
        for (BlockFace face : FACES) {
            if (block.getRelative(face).getType().isAir()) {
                return true;
            }
        }
        return false;
    }

    private static Location airNextTo(Block ore) {
        for (BlockFace face : FACES) {
            Block next = ore.getRelative(face);
            if (next.getType().isAir()) {
                return next.getLocation().add(0.5, 0.5, 0.5);
            }
        }
        return ore.getLocation().add(0.5, 0.5, 0.5);
    }

    private static int distanceSquared(Block a, Block b) {
        int x = a.getX() - b.getX();
        int y = a.getY() - b.getY();
        int z = a.getZ() - b.getZ();
        return x * x + y * y + z * z;
    }
}

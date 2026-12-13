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
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Allay Miner (docs/allay.md, D35), Rare, pickaxe. Every {@code interval-ticks} (5 s) the Allay mines X exposed
 * natural ores (touching air) within {@code radius} blocks of the player; X = the Rank. It flies to the nearest ore
 * ({@link AllayService#send}), breaks them through {@link BlockBreaker} with {@link BlockBreaker.Options#ALLAY}
 * (the player's XP, Cache, Mastery, Fortune and Smelt; Finds x0.25; no durability; harvest check) and flies back.
 * Numbers: config {@code runes.allay_miner}.
 */
@AutoService(RuneModule.class)
public final class AllayMinerModule implements RuneModule {

    static final String ID = "allay_miner";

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
        var interval = config.runeNumber(ID, "interval-ticks");
        var radius = config.runeNumber(ID, "radius");
        var scanCap = config.runeNumber(ID, "scan-cap");
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model: the Allay Rune look is a design ticket (docs/allay.md).
                .model("ore_sense")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.PICKAXE))
                .job(CoreJobs.MINING)
                .look(RuneLook.ALLAY)
                .require("interval-ticks", "radius", "scan-cap")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        AllayService allay = ctx.get(AllayService.class);
        allay.registerHeld(ID, Material.IRON_PICKAXE);
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        int rad = (int) radius.getAsDouble();
        int cap = (int) scanCap.getAsDouble();
        ctx.get(Heartbeat.class)
                .every((int) interval.getAsDouble(), (player, effects) ->
                        beat(player, effects, allay, breaker, tracker, rad, cap));
    }

    private static void beat(
            Player player,
            ActiveEffects effects,
            AllayService allay,
            BlockBreaker breaker,
            BlockTracker tracker,
            int radius,
            int cap) {
        var from = effects.allayTool(player, ID);
        if (from.isEmpty() || allay.allayOf(player).isEmpty() || allay.busy(player)) {
            return;
        }
        int slot = from.get().slot();
        int count = (int) Stacking.total(ID, from.get().sources());
        ItemStack tool = player.getInventory().getItem(slot);
        if (count <= 0 || !breaker.usable(tool)) {
            return;
        }
        Block center = player.getLocation().getBlock();
        List<Block> candidates = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.sphere(radius, cap)) {
            Block block = offset.of(center);
            if (isTarget(block, tracker) && block.isPreferredTool(tool)) {
                candidates.add(block);
            }
        }
        List<Block> picked = AllayMinerPicks.nearest(candidates, block -> distanceSquared(block, center), count);
        if (picked.isEmpty()) {
            return;
        }
        Location spot = airNextTo(picked.get(0));
        allay.send(player, spot, Material.IRON_PICKAXE, () -> {
            // The player may have moved tools during the flight: pick the best hotbar tool again.
            var now = effects.allayTool(player, ID);
            if (now.isEmpty() || !breaker.usable(player.getInventory().getItem(now.get().slot()))) {
                return;
            }
            int useSlot = now.get().slot();
            // The world may have changed during the flight: check again.
            List<Block> still = picked.stream().filter(block -> isTarget(block, tracker)).toList();
            if (still.isEmpty()) {
                return;
            }
            EffectUsedEvent.fire(player, ID, spot, still, 0);
            breaker.breakAll(player, still, BlockBreaker.Options.ALLAY, useSlot);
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

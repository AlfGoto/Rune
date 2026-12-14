package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TreeFelled;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.planting.Replanter;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.woodcutting.ReplantRules;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * Allay Forester (docs/allay.md, D35), Rare, axe. When you fell a tree ({@link TreeFelled}), the Allay flies to
 * where it stood and plants a matching sapling from your inventory ({@link Replanter}): one on each base log, then
 * extra ones on free soil within {@code spot-radius} blocks, up to Rank saplings in all. No sapling in the
 * inventory = nothing planted. Numbers: config {@code runes.allay_forester}.
 */
@AutoService(RuneModule.class)
public final class AllayForesterModule implements RuneModule {

    static final String ID = "allay_forester";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, AllayModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var radius = ctx.config().runeNumber(ID, "spot-radius");
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model: the Allay Rune look is a design ticket (docs/allay.md).
                .model("ore_sense")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.AXE))
                .job(CoreJobs.WOODCUTTING)
                .look(RuneLook.ALLAY)
                .require("spot-radius")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        AllayService allay = ctx.get(AllayService.class);
        allay.registerHeld(ID, Material.OAK_SAPLING);
        ctx.listen(new Forester(ctx.plugin(), allay, ctx.get(ActiveEffects.class), (int) radius.getAsDouble()));
    }

    private static final class Forester implements Listener {
        private final Plugin plugin;
        private final AllayService allay;
        private final ActiveEffects active;
        private final int radius;

        Forester(Plugin plugin, AllayService allay, ActiveEffects active, int radius) {
            this.plugin = plugin;
            this.allay = allay;
            this.active = active;
            this.radius = radius;
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onTreeFelled(TreeFelled event) {
            Player player = event.player();
            int count = (int) Stacking.total(ID, active.tool(player));
            List<Block> bases = event.bases();
            if (count <= 0 || bases.isEmpty() || allay.allayOf(player).isEmpty()) {
                return;
            }
            // The wood type comes from the last log: the only log still in the world.
            Optional<Material> found = ReplantRules.saplingFor(event.lastLog().getType());
            if (found.isEmpty()) {
                return;
            }
            Material sapling = found.get();
            if (!player.getInventory().contains(sapling)) {
                return;
            }
            Location spot = bases.get(0).getLocation().add(0.5, 1.5, 0.5);
            // One tick later: the last log is still in the world while TreeFelled runs.
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) {
                    return;
                }
                allay.send(player, spot, sapling, () -> plantAll(player, bases, sapling, count));
            });
        }

        private void plantAll(Player player, List<Block> bases, Material sapling, int count) {
            if (Stacking.total(ID, active.tool(player)) <= 0) {
                return;
            }
            BlockData data = sapling.createBlockData();
            List<Block> planted = new ArrayList<>();
            int target = Math.max(count, bases.size());
            for (Block base : bases) {
                if (Replanter.plant(player, base, data, sapling)) {
                    planted.add(base);
                }
            }
            if (planted.size() < target) {
                for (Block extra : freeSpots(bases.get(0), data, bases)) {
                    if (planted.size() >= target) {
                        break;
                    }
                    if (Replanter.plant(player, extra, data, sapling)) {
                        planted.add(extra);
                    }
                }
            }
            if (!planted.isEmpty()) {
                EffectUsedEvent.fire(
                        player, ID, planted.get(0).getLocation().add(0.5, 0.5, 0.5), planted, 0);
            }
        }

        /** Free spots near the stump where the sapling can stand, nearest first (never the bases). */
        private List<Block> freeSpots(Block origin, BlockData data, List<Block> bases) {
            List<Block> spots = new ArrayList<>();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    for (int dy = 1; dy >= -2; dy--) {
                        Block block = origin.getRelative(dx, dy, dz);
                        if (!bases.contains(block)
                                && (block.getType().isAir() || block.isReplaceable())
                                && data.isSupported(block)) {
                            spots.add(block);
                            break;
                        }
                    }
                }
            }
            spots.sort(Comparator.comparingDouble(
                    block -> block.getLocation().distanceSquared(origin.getLocation())));
            return spots;
        }
    }
}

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
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * Allay Leaf Clearer (docs/allay.md, D35), Rare, axe. When you fell a tree ({@link TreeFelled}), the Allay flies to
 * where it stood and clears the natural leaves around it: every leaf within Rank-based radius (value blocks) of
 * the stump, up to {@code height} blocks up. Broken through {@link BlockBreaker} with
 * {@link BlockBreaker.Options#ALLAY} (drops go to you, leaf Finds roll at x0.25). Numbers: config
 * {@code runes.allay_leaf_clearer}.
 */
@AutoService(RuneModule.class)
public final class AllayLeafClearerModule implements RuneModule {

    static final String ID = "allay_leaf_clearer";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, AllayModule.class, BlockBreakerModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var height = ctx.config().runeNumber(ID, "height");
        var scanCap = ctx.config().runeNumber(ID, "scan-cap");
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model: the Allay Rune look is a design ticket (docs/allay.md).
                .model("ore_sense")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.AXE))
                .job(CoreJobs.WOODCUTTING)
                .look(RuneLook.ALLAY)
                .require("height", "scan-cap")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        AllayService allay = ctx.get(AllayService.class);
        allay.registerHeld(ID, Material.IRON_AXE);
        ctx.listen(new Clearer(
                ctx.plugin(),
                allay,
                ctx.get(ActiveEffects.class),
                ctx.get(BlockBreaker.class),
                (int) height.getAsDouble(),
                (int) scanCap.getAsDouble()));
    }

    private static final class Clearer implements Listener {
        private final Plugin plugin;
        private final AllayService allay;
        private final ActiveEffects active;
        private final BlockBreaker breaker;
        private final int height;
        private final int cap;

        Clearer(Plugin plugin, AllayService allay, ActiveEffects active, BlockBreaker breaker, int height, int cap) {
            this.plugin = plugin;
            this.allay = allay;
            this.active = active;
            this.breaker = breaker;
            this.height = height;
            this.cap = cap;
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onTreeFelled(TreeFelled event) {
            Player player = event.player();
            int radius = (int) Stacking.total(ID, active.tool(player));
            if (radius <= 0 || event.bases().isEmpty() || allay.allayOf(player).isEmpty() || allay.busy(player)) {
                return;
            }
            Block origin = event.bases().get(0);
            Location spot = origin.getLocation().add(0.5, 2.5, 0.5);
            int slot = player.getInventory().getHeldItemSlot();
            // One tick later: the last log is still in the world while TreeFelled runs.
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) {
                    return;
                }
                allay.send(player, spot, Material.IRON_AXE, () -> clear(player, origin, radius, slot));
            });
        }

        private void clear(Player player, Block origin, int radius, int slot) {
            if (Stacking.total(ID, active.tool(player)) <= 0 || !breaker.usable(player.getInventory().getItem(slot))) {
                return;
            }
            List<Block> leaves = leavesAround(origin, radius);
            if (leaves.isEmpty()) {
                return;
            }
            EffectUsedEvent.fire(player, ID, origin.getLocation().add(0.5, 3.5, 0.5), leaves, radius);
            breaker.breakAll(player, leaves, BlockBreaker.Options.ALLAY, slot);
        }

        /** Natural leaves (never player-placed: those are persistent) around the stump, nearest first, capped. */
        private List<Block> leavesAround(Block origin, int radius) {
            List<Block> found = new ArrayList<>();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    for (int dy = 0; dy <= height; dy++) {
                        Block block = origin.getRelative(dx, dy, dz);
                        if (Tag.LEAVES.isTagged(block.getType())
                                && block.getBlockData() instanceof Leaves data
                                && !data.isPersistent()) {
                            found.add(block);
                        }
                    }
                }
            }
            found.sort(Comparator.comparingDouble(
                    block -> block.getLocation().distanceSquared(origin.getLocation())));
            return found.size() > cap ? new ArrayList<>(found.subList(0, cap)) : found;
        }
    }
}

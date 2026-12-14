package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.area.Shapes;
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
import org.bukkit.scheduler.BukkitRunnable;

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
        var slice = ctx.config().runeNumber(ID, "slice");
        var scanCap = ctx.config().runeNumber(ID, "scan-cap");
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model: the Allay Rune look is a design ticket (docs/allay.md).
                .model("ore_sense")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.AXE))
                .job(CoreJobs.WOODCUTTING)
                .look(RuneLook.ALLAY)
                .require("height", "scan-cap", "slice")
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
                (int) scanCap.getAsDouble(),
                (int) slice.getAsDouble()));
    }

    private static final class Clearer implements Listener {
        private final Plugin plugin;
        private final AllayService allay;
        private final ActiveEffects active;
        private final BlockBreaker breaker;
        private final int height;
        private final int cap;
        private final int slice;

        Clearer(Plugin plugin, AllayService allay, ActiveEffects active, BlockBreaker breaker, int height, int cap, int slice) {
            this.plugin = plugin;
            this.allay = allay;
            this.active = active;
            this.breaker = breaker;
            this.height = height;
            this.cap = cap;
            this.slice = slice;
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
            // Scanned a slice per tick so no tick checks thousands of blocks (D43); sorted nearest first at the end.
            List<Shapes.Offset> offsets = Shapes.box(radius, 0, height, radius, Shapes.NO_CAP);
            List<Block> leaves = new ArrayList<>();
            new BukkitRunnable() {
                int cursor;

                @Override
                public void run() {
                    int to = cursor + slice;
                    scanSlice(origin, offsets, cursor, to, leaves);
                    cursor = to;
                    if (cursor < offsets.size()) {
                        return;
                    }
                    cancel();
                    if (!player.isOnline() || leaves.isEmpty()) {
                        return;
                    }
                    // Whole scan done: sort by distance, then cut to the cap, so the nearest leaves go first.
                    leaves.sort(Comparator.comparingDouble(b -> distanceSquared(b, origin)));
                    List<Block> picked = leaves.size() > cap ? new ArrayList<>(leaves.subList(0, cap)) : leaves;
                    EffectUsedEvent.fire(player, ID, origin.getLocation().add(0.5, 3.5, 0.5), picked, radius);
                    breaker.breakAll(player, picked, BlockBreaker.Options.ALLAY, slot);
                }
            }.runTaskTimer(plugin, 0L, 1L);
        }

        private static double distanceSquared(Block a, Block b) {
            double dx = a.getX() - b.getX();
            double dy = a.getY() - b.getY();
            double dz = a.getZ() - b.getZ();
            return dx * dx + dy * dy + dz * dz;
        }

        /** Natural leaves (never player-placed: those are persistent) in {@code offsets[from, to)}; skips unloaded chunks. */
        private static void scanSlice(Block origin, List<Shapes.Offset> offsets, int from, int to, List<Block> out) {
            var world = origin.getWorld();
            for (int i = from; i < Math.min(to, offsets.size()); i++) {
                Block block = offsets.get(i).of(origin);
                if (world.isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                        && Tag.LEAVES.isTagged(block.getType())
                        && block.getBlockData() instanceof Leaves data
                        && !data.isPersistent()) {
                    out.add(block);
                }
            }
        }
    }
}

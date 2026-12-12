package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.trees.TreeScan;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Cooldowns;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.woodcutting.RelicTraits;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Worldfeller (docs/jobs/woodcutting.md): a right-click (in air or on a block) sends a wave of evoker fangs in a cone in front of
 * the player and fells every whole tree that has a log in the cone (its connected logs of the same wood type, then
 * its canopy). Blocks go through {@link BlockBreaker} (full Job XP, Cache roll, tool wear); the drops go to the
 * inventory through the Trait's Magnet binding. The fangs hurt mobs only (see {@link FangLineListener}).
 * Cooldown per player, in memory.
 */
final class FangWaveListener implements Listener {

    /** Logs are searched from this far below the player to {@code range} above. */
    private static final int BELOW = 2;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final TreeScan scan;
    private final BlockBreaker multiBreak;
    private final Predicate<ItemStack> isBroken;
    private final int range;
    private final double halfAngle;
    private final int treeCap;
    private final int maxBlocks;
    private final double cooldownSeconds;
    private final Map<UUID, Long> readyAt = new HashMap<>();

    FangWaveListener(
            Plugin plugin,
            ItemRegistry items,
            ToolLoadout loadout,
            BlockTracker tracker,
            TreeScan scan,
            BlockBreaker multiBreak,
            Predicate<ItemStack> isBroken,
            int range,
            double halfAngleDegrees,
            int treeCap,
            int maxBlocks,
            double cooldownSeconds) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.tracker = tracker;
        this.scan = scan;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
        this.range = range;
        this.halfAngle = halfAngleDegrees;
        this.treeCap = treeCap;
        this.maxBlocks = maxBlocks;
        this.cooldownSeconds = cooldownSeconds;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        readyAt.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onClick(RuneClickEvent event) {
        ItemStack tool = event.item();
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return;
        }
        if (Stacking.total(RelicTraits.FANG_WAVE, loadout.sources(tool, player)) <= 0) {
            return;
        }
        long now = System.currentTimeMillis();
        long ready = readyAt.getOrDefault(player.getUniqueId(), 0L);
        if (ready > now) {
            double secondsLeft = Math.ceil((ready - now) / 100.0) / 10.0;
            items.of(tool).ifPresent(item -> player.sendActionBar(Component.translatable(
                            "rune.feedback.active_cooldown",
                            "%s is recharging: %ss",
                            Component.translatable(item.translationKey(), item.fallbackName()),
                            Component.text(String.valueOf(secondsLeft)))
                    .color(NamedTextColor.RED)));
            return;
        }
        readyAt.put(
                player.getUniqueId(), now + Math.round(Cooldowns.reduced(cooldownSeconds, loadout, tool) * 1000));
        Vector direction = player.getEyeLocation().getDirection().setY(0);
        if (direction.lengthSquared() < 1.0E-6) {
            direction = player.getLocation().getDirection().setY(0);
        }
        if (direction.lengthSquared() < 1.0E-6) {
            return;
        }
        direction.normalize();
        spawnFangs(player, direction);
        multiBreak.breakAll(
                player, treesInCone(player.getLocation(), direction), held -> items.of(held).isPresent() && !isBroken.test(held));
    }

    /** Rows of fangs every 2 blocks, as wide as the cone at that distance; a row runs a tick after the one before. */
    private void spawnFangs(Player player, Vector direction) {
        Location origin = player.getLocation();
        Vector side = new Vector(-direction.getZ(), 0, direction.getX());
        double tan = Math.tan(Math.toRadians(halfAngle));
        for (int distance = 2; distance <= range; distance += 2) {
            int half = (int) Math.floor(distance * tan);
            for (int lateral = -half; lateral <= half; lateral += 2) {
                Location at = FangLineListener.ground(
                        origin.clone().add(direction.clone().multiply(distance)).add(side.clone().multiply(lateral)));
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    World world = at.getWorld();
                    if (world != null) {
                        world.spawn(at, EvokerFangs.class, fangs -> fangs.setOwner(player));
                    }
                }, distance / 2);
            }
        }
    }

    /** The blocks to break: for each tree with a log in the cone, its logs and canopy, up to {@code maxBlocks}. */
    private List<Block> treesInCone(Location origin, Vector direction) {
        Set<Block> done = new HashSet<>();
        Set<Block> out = new LinkedHashSet<>();
        Block center = origin.getBlock();
        search:
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                if (!RelicTraits.inCone(direction.getX(), direction.getZ(), dx, dz, range, halfAngle)) {
                    continue;
                }
                for (int dy = -BELOW; dy <= range; dy++) {
                    Block log = center.getRelative(dx, dy, dz);
                    if (!Tag.LOGS.isTagged(log.getType())
                            || tracker.has(log, BlockTag.PLACED)
                            || !done.add(log)) {
                        continue;
                    }
                    List<Block> logs = scan.scan(log, treeCap);
                    done.addAll(logs);
                    // A tree is felled whole or not at all: it is added only if all its blocks fit under the cap.
                    Set<Block> tree = new LinkedHashSet<>();
                    tree.add(log);
                    tree.addAll(logs);
                    tree.addAll(scan.scanTree(log, treeCap));
                    Set<Block> extra = new LinkedHashSet<>(tree);
                    extra.removeAll(out);
                    if (out.size() + extra.size() > maxBlocks) {
                        break search;
                    }
                    out.addAll(extra);
                }
            }
        }
        return List.copyOf(out);
    }
}

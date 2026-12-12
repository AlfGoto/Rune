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
import java.util.ArrayList;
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
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Evoker's Hatchet (docs/jobs/woodcutting.md): a right-click (in air or on a block) sends a line of evoker fangs in front of the
 * player, over a set range. The fangs hurt mobs (vanilla fangs, the player is their owner) and every tree
 * touching the line is felled: its connected logs of the same wood type, then its canopy. Blocks go through
 * {@link BlockBreaker} (full Job XP, Cache roll, tool wear). Cooldown per player, in memory.
 */
final class FangLineListener implements Listener {

    /** The line is walked in steps of one block; trees within this many blocks of the line are felled. */
    private static final int SIDE = 1;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final TreeScan scan;
    private final BlockBreaker multiBreak;
    private final Predicate<ItemStack> isBroken;
    private final int range;
    private final int treeCap;
    private final double cooldownSeconds;
    private final Map<UUID, Long> readyAt = new HashMap<>();

    FangLineListener(
            Plugin plugin,
            ItemRegistry items,
            ToolLoadout loadout,
            BlockTracker tracker,
            TreeScan scan,
            BlockBreaker multiBreak,
            Predicate<ItemStack> isBroken,
            int range,
            int treeCap,
            double cooldownSeconds) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.tracker = tracker;
        this.scan = scan;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
        this.range = range;
        this.treeCap = treeCap;
        this.cooldownSeconds = cooldownSeconds;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        readyAt.remove(event.getPlayer().getUniqueId());
    }

    /** The fangs hurt mobs only: a player's fangs never damage another player. Natural evoker fangs are untouched. */
    @EventHandler(ignoreCancelled = true)
    public void onFangDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof EvokerFangs fangs
                && fangs.getOwner() instanceof Player
                && event.getEntity() instanceof Player) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(RuneClickEvent event) {
        ItemStack tool = event.item();
        Player player = event.player();
        if (event.click() != ClickType.RIGHT || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return;
        }
        if (Stacking.total(RelicTraits.FANG_LINE, loadout.sources(tool, player)) <= 0) {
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
        List<Location> line = new ArrayList<>();
        for (int i = 1; i <= range; i++) {
            line.add(player.getLocation().add(direction.clone().multiply(i)));
        }
        spawnFangs(player, line);
        multiBreak.breakAll(player, treesOnLine(line), held -> items.of(held).isPresent() && !isBroken.test(held));
    }

    /** One fang per block of the line, a tick apart so they run forward like an evoker's. */
    private void spawnFangs(Player player, List<Location> line) {
        for (int i = 0; i < line.size(); i++) {
            Location at = ground(line.get(i));
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                World world = at.getWorld();
                if (world != null) {
                    world.spawn(at, EvokerFangs.class, fangs -> fangs.setOwner(player));
                }
            }, i);
        }
    }

    /** The first air block above solid ground near the point (2 up, 3 down), or the point itself. */
    static Location ground(Location point) {
        Block block = point.getBlock();
        for (int dy = 2; dy >= -3; dy--) {
            Block candidate = block.getRelative(0, dy, 0);
            if (candidate.getType().isAir() && candidate.getRelative(0, -1, 0).getType().isSolid()) {
                return candidate.getLocation().add(0.5, 0, 0.5);
            }
        }
        return point;
    }

    /** The blocks to break: for each tree that touches the line, its logs and canopy. */
    private List<Block> treesOnLine(List<Location> line) {
        Set<Block> done = new HashSet<>();
        Set<Block> out = new LinkedHashSet<>();
        for (Location point : line) {
            Block center = point.getBlock();
            for (int dx = -SIDE; dx <= SIDE; dx++) {
                for (int dz = -SIDE; dz <= SIDE; dz++) {
                    for (int dy = -1; dy <= 3; dy++) {
                        Block log = center.getRelative(dx, dy, dz);
                        if (!Tag.LOGS.isTagged(log.getType())
                                || tracker.has(log, BlockTag.PLACED)
                                || !done.add(log)) {
                            continue;
                        }
                        List<Block> logs = scan.scan(log, treeCap);
                        done.addAll(logs);
                        out.add(log);
                        out.addAll(logs);
                        out.addAll(scan.scanTree(log, treeCap));
                    }
                }
            }
        }
        return List.copyOf(out);
    }
}

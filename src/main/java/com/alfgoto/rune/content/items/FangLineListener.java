package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.trees.TreeScan;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.woodcutting.RelicTraits;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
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

    private static final String COOLDOWN_KEY = "trait:fang_line";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final BlockTracker tracker;
    private final TreeScan scan;
    private final BlockBreaker multiBreak;
    private final Predicate<ItemStack> isBroken;
    private final int range;
    private final int treeCap;
    private final double cooldownSeconds;
    private final CooldownService cooldowns;
    private final Echoes echoes;

    FangLineListener(
            Plugin plugin,
            ItemRegistry items,
            ActiveEffects effects,
            CooldownService cooldowns,
            BlockTracker tracker,
            TreeScan scan,
            BlockBreaker multiBreak,
            Predicate<ItemStack> isBroken,
            int range,
            int treeCap,
            double cooldownSeconds,
            Echoes echoes) {
        this.echoes = echoes;
        this.plugin = plugin;
        this.items = items;
        this.effects = effects;
        this.cooldowns = cooldowns;
        this.tracker = tracker;
        this.scan = scan;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
        this.range = range;
        this.treeCap = treeCap;
        this.cooldownSeconds = cooldownSeconds;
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
        if (Stacking.total(RelicTraits.FANG_LINE, effects.tool(player)) <= 0) {
            return;
        }
        if (cooldowns.blocked(player, COOLDOWN_KEY, tool)) {
            return;
        }
        cooldowns.start(player, COOLDOWN_KEY, cooldownSeconds);
        if (fangLine(player)) {
            echoes.fired(player, () -> holds(player) && fangLine(player));
        }
    }

    private boolean holds(Player player) {
        return Stacking.total(RelicTraits.FANG_LINE, effects.tool(player)) > 0;
    }

    /** The line of fangs and the felled trees (free: the cooldown is started by the click). */
    private boolean fangLine(Player player) {
        Vector direction = EvokerFang.flatAim(player);
        if (direction == null) {
            return false;
        }
        List<Location> line = new ArrayList<>();
        for (int i = 1; i <= range; i++) {
            line.add(player.getLocation().add(direction.clone().multiply(i)));
        }
        spawnFangs(player, line);
        multiBreak.breakAll(player, treesOnLine(line));
        return true;
    }

    /** One fang per block of the line, a tick apart so they run forward like an evoker's. */
    private void spawnFangs(Player player, List<Location> line) {
        for (int i = 0; i < line.size(); i++) {
            EvokerFang.spawn(plugin, player, line.get(i), i);
        }
    }

    /** The blocks to break: for each tree that touches the line, its logs and canopy. */
    private List<Block> treesOnLine(List<Location> line) {
        Set<Block> done = new HashSet<>();
        Set<Block> out = new LinkedHashSet<>();
        for (Location point : line) {
            Block center = point.getBlock();
            for (Shapes.Offset offset : Shapes.box(SIDE, 1, 3, SIDE, Shapes.NO_CAP)) {
                Block log = offset.of(center);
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
        return List.copyOf(out);
    }
}

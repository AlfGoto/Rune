package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.gameplay.detection.OreRevealEvent;
import com.alfgoto.rune.gameplay.finds.FindEngine;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Dowser's Shovel (docs/jobs/excavation.md): every {@code interval} seconds, natural blocks within the radius that
 * <b>will</b> drop a Find glow (Block Reveal, through {@link OreRevealEvent}). It peeks at the stable Find roll
 * with the same chance the dig uses (no Area multiplier: the player breaks the block), so exactly the glowing blocks
 * drop a Find. Block Reveal removes the glow when the block is mined and never doubles it.
 */
public final class DowserShovelListener {

    /** The effect id of the Trait binding. Its value is the radius in blocks. */
    public static final String ID = "dowsing";

    /** The effect id of the scan interval in seconds. A tool without it scans every {@code intervalSeconds}. */
    public static final String INTERVAL_ID = "dowsing_interval";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects active;
    private final FindEngine finds;
    private final Predicate<ItemStack> isBroken;
    private final int intervalSeconds;
    private final int glowSeconds;

    public DowserShovelListener(
            Plugin plugin,
            ItemRegistry items,
            ActiveEffects active,
            FindEngine finds,
            Predicate<ItemStack> isBroken,
            int intervalSeconds,
            int glowSeconds) {
        this.plugin = plugin;
        this.items = items;
        this.active = active;
        this.finds = finds;
        this.isBroken = isBroken;
        this.intervalSeconds = Math.max(1, intervalSeconds);
        this.glowSeconds = Math.max(1, glowSeconds);
    }

    /** Subscribes the scan: once a second, on tick 1 of the cycle (as the old timer did). */
    public void start(Heartbeat heartbeat) {
        heartbeat.every(20, 1, (player, effects) -> scanFor(player));
    }

    void scanFor(Player player) {
        // A dig in creative drops no Find (FindDropListener) and spectators cannot dig: nothing may glow.
        GameMode mode = player.getGameMode();
        if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
            return;
        }
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (tool == null || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return;
        }
        List<Stacking.Source> sources = active.tool(player);
        int radius = (int) Math.floor(Stacking.total(ID, sources));
        if (radius <= 0) {
            return;
        }
        int interval = (int) Math.floor(Stacking.total(INTERVAL_ID, sources));
        // One run per 20 ticks, so the server tick / 20 counts seconds without a shared counter.
        long seconds = plugin.getServer().getCurrentTick() / 20;
        if (seconds % (interval > 0 ? interval : intervalSeconds) != 0) {
            return;
        }
        List<Block> shown = scan(player, radius);
        if (!shown.isEmpty()) {
            plugin.getServer().getPluginManager().callEvent(new OreRevealEvent(player, shown, glowSeconds * 20));
        }
    }

    /** The natural blocks within {@code radius} of the player that drop a Find when the player digs them. */
    List<Block> scan(Player player, int radius) {
        World world = player.getWorld();
        Block center = player.getLocation().getBlock();
        double multiplier = finds.findChance().multiplier(player);
        List<Block> result = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.sphere(radius, Shapes.NO_CAP)) {
            if (!world.isChunkLoaded((center.getX() + offset.x()) >> 4, (center.getZ() + offset.z()) >> 4)) {
                continue;
            }
            Block block = offset.of(center);
            if (finds.peek(block, multiplier)) {
                result.add(block);
            }
        }
        return result;
    }
}

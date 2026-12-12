package com.alfgoto.rune.gameplay.excavation;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.function.Predicate;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.plugin.Plugin;

/**
 * Telluric Spade self-repair: once a second, a player who holds a tool with the {@link #ID} Trait in the main hand,
 * under open sky in daylight, gets durability points back. The binding value is the points per second. Open sky =
 * nothing blocks the column above the head (leaves count as cover); daylight = day time in a world with a day
 * cycle, and no thunderstorm. A Broken tool is not repaired: it is fixed at an anvil.
 */
public final class SkyRepair implements Runnable {

    /** Effect id: durability points repaired each second under open sky in daylight. */
    public static final String ID = "sky_repair";

    /** The timer period: once a second. */
    public static final long PERIOD_TICKS = 20;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects active;
    private final Predicate<ItemStack> isBroken;

    public SkyRepair(Plugin plugin, ItemRegistry items, ActiveEffects active, Predicate<ItemStack> isBroken) {
        this.plugin = plugin;
        this.items = items;
        this.active = active;
        this.isBroken = isBroken;
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            repair(player);
        }
    }

    private void repair(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (items.of(tool).filter(item -> item.toolSpec().isPresent()).isEmpty()
                || isBroken.test(tool)
                || !(tool.getItemMeta() instanceof Damageable meta)
                || meta.getDamage() <= 0) {
            return;
        }
        int points = (int) Stacking.total(ID, active.tool(player));
        if (points <= 0 || !underOpenSky(player.getEyeLocation())) {
            return;
        }
        meta.setDamage(Math.max(0, meta.getDamage() - points));
        tool.setItemMeta(meta);
        player.getInventory().setItemInMainHand(tool);
    }

    /** True in daylight (no storm) with no block above {@code eye}. */
    static boolean underOpenSky(Location eye) {
        World world = eye.getWorld();
        if (world == null
                || world.getEnvironment() != World.Environment.NORMAL
                || !world.isDayTime()
                || world.isThundering()) {
            return false;
        }
        return world.getHighestBlockYAt(eye, HeightMap.MOTION_BLOCKING) < eye.getBlockY();
    }
}

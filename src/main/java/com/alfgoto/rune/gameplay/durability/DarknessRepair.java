package com.alfgoto.rune.gameplay.durability;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.plugin.Plugin;

/**
 * Self-repair in total darkness (Briseroc Trait). Once a second, a player who holds a Rune Tool with this effect
 * in the main hand, standing in total darkness (light level 0 at the eyes, sky light included), gets durability
 * points back. The value of the effect is the points per second. A Broken tool is repaired too.
 */
public final class DarknessRepair implements Runnable {

    /** Effect id: durability points repaired each second in total darkness. */
    public static final String ID = "darkness_repair";

    /** The timer period: once a second. */
    public static final long PERIOD_TICKS = 20;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;

    public DarknessRepair(Plugin plugin, ItemRegistry items, ToolLoadout loadout) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            repair(player);
        }
    }

    /** One repair step for one player (called by the Heartbeat). */
    public void repair(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (items.of(tool).filter(item -> item.toolSpec().isPresent()).isEmpty()
                || !(tool.getItemMeta() instanceof Damageable meta)
                || meta.getDamage() <= 0) {
            return;
        }
        int points = (int) Stacking.total(ID, loadout.sources(tool, player));
        if (points <= 0 || player.getEyeLocation().getBlock().getLightLevel() > 0) {
            return;
        }
        meta.setDamage(Math.max(0, meta.getDamage() - points));
        tool.setItemMeta(meta);
        player.getInventory().setItemInMainHand(tool);
    }
}

package com.alfgoto.rune.gameplay.excavation;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Soul Shovel: while an unbroken tool with the {@link #SOUL_STRIDE} Trait is in the main hand and the player stands
 * on soul sand or soul soil, soul sand does not slow them (movement efficiency pushed to 1, like a full Soul
 * Speed). Checked every 2 ticks.
 */
public final class SoulStrideTask implements Runnable {

    /** The effect id of the soul stride Trait binding. The binding value is 1 (on). */
    public static final String SOUL_STRIDE = "soul_stride";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;
    private final NamespacedKey key;

    public SoulStrideTask(Plugin plugin, ItemRegistry items, ToolLoadout loadout, Predicate<ItemStack> isBroken) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.isBroken = isBroken;
        this.key = new NamespacedKey(plugin, "held_soul_stride");
    }

    /** Starts the repeating check. */
    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this, 2L, 2L);
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            set(player, immune(player) && onSoul(player));
        }
    }

    boolean immune(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        return tool != null
                && !tool.getType().isAir()
                && items.of(tool).isPresent()
                && !isBroken.test(tool)
                && loadout.total(tool, SOUL_STRIDE) > 0;
    }

    private static boolean onSoul(Player player) {
        Material below = player.getLocation().clone().subtract(0, 0.5, 0).getBlock().getType();
        return below == Material.SOUL_SAND || below == Material.SOUL_SOIL;
    }

    /** Adds (or removes) the transient modifier; transient, so it never outlives a restart. */
    private void set(Player player, boolean on) {
        AttributeInstance attribute = player.getAttribute(Attribute.MOVEMENT_EFFICIENCY);
        if (attribute == null) {
            return;
        }
        boolean has = attribute.getModifier(key) != null;
        if (on && !has) {
            attribute.addTransientModifier(new AttributeModifier(key, 1, AttributeModifier.Operation.ADD_NUMBER));
        } else if (!on && has) {
            attribute.removeModifier(key);
        }
    }
}

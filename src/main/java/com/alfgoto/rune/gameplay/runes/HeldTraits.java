package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Effects that work while a Rune Tool is held in the main hand (Trait bindings or installed Runes), checked
 * every couple of ticks:
 * <ul>
 *   <li>{@value #NO_WATER_PENALTY}: cancels the vanilla underwater mining penalty.</li>
 *   <li>{@value #WATER_STRIDE}: water does not slow swimming (water movement efficiency pushed to 1).</li>
 * </ul>
 */
public final class HeldTraits implements Runnable {

    public static final String NO_WATER_PENALTY = "no_water_penalty";
    public static final String WATER_STRIDE = "water_stride";

    /** Vanilla underwater mining speed attribute is 0.2; +0.8 brings it back to 1. */
    private static final double WATER_PENALTY_FIX = 0.8;

    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;
    private final Plugin plugin;
    private final NamespacedKey waterKey;
    private final NamespacedKey strideKey;

    public HeldTraits(Plugin plugin, ToolLoadout loadout, Predicate<ItemStack> isBroken) {
        this.plugin = plugin;
        this.loadout = loadout;
        this.isBroken = isBroken;
        this.waterKey = new NamespacedKey(plugin, "held_no_water_penalty");
        this.strideKey = new NamespacedKey(plugin, "held_water_stride");
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            List<Stacking.Source> sources =
                    hand.getType().isAir() || isBroken.test(hand) ? List.of() : loadout.sources(hand, player);
            penalties(player, sources);
        }
    }

    /** Removes everything this class put on players and in their view (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            set(player.getAttribute(Attribute.SUBMERGED_MINING_SPEED), waterKey, 0, AttributeModifier.Operation.ADD_NUMBER);
            set(player.getAttribute(Attribute.WATER_MOVEMENT_EFFICIENCY), strideKey, 0,
                    AttributeModifier.Operation.ADD_NUMBER);
        }
    }

    private void penalties(Player player, List<Stacking.Source> sources) {
        boolean noWater = Stacking.total(NO_WATER_PENALTY, sources) > 0;
        boolean stride = Stacking.total(WATER_STRIDE, sources) > 0;
        set(player.getAttribute(Attribute.WATER_MOVEMENT_EFFICIENCY), strideKey, stride ? 1 : 0,
                AttributeModifier.Operation.ADD_NUMBER);
        set(player.getAttribute(Attribute.SUBMERGED_MINING_SPEED), waterKey, noWater ? WATER_PENALTY_FIX : 0,
                AttributeModifier.Operation.ADD_NUMBER);
    }

    /** Sets (or, with 0, removes) a transient modifier. Does nothing when it already has this amount. */
    private static void set(AttributeInstance attribute, NamespacedKey key, double amount,
            AttributeModifier.Operation operation) {
        if (attribute == null) {
            return;
        }
        AttributeModifier current = attribute.getModifier(key);
        if (current != null && current.getAmount() == amount) {
            return;
        }
        if (current != null) {
            attribute.removeModifier(key);
        }
        if (amount != 0) {
            attribute.addTransientModifier(new AttributeModifier(key, amount, operation));
        }
    }
}

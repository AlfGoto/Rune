package com.alfgoto.rune.gameplay.runes;

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Hidden real vanilla enchantments for armor Runes (D46), for the effects that have no attribute (Thorns, Frost
 * Walker). A Rune effect id is bound to an enchantment; the level on each worn piece is that piece's Rune value
 * ({@link ActiveEffects#perPiece}). The enchantment is set and removed only here, never shown in the tooltip, and
 * a Broken piece (no Rune source) loses it. Vanilla enchanting stays disabled for players.
 *
 * <p>Runs on {@link ActiveEffectsChangedEvent} and on armor change. A piece taken off keeps its enchantment until it
 * is worn again (it is inert and hidden), unless its Rune is removed: that clears it at once.
 */
public final class HiddenEnchantments implements Listener {

    private final ActiveEffects effects;
    private final Map<String, Enchantment> bindings = new LinkedHashMap<>();

    public HiddenEnchantments(ActiveEffects effects) {
        this.effects = effects;
    }

    /** Levels {@code effectId} (a Rune value) as {@code enchantment} on every worn armor piece. */
    public void bind(String effectId, Enchantment enchantment) {
        bindings.put(effectId, enchantment);
    }

    /**
     * Sets {@code enchantment} to {@code level} on {@code stack} (0 removes it) and hides it from the tooltip.
     * Returns whether the stack changed.
     */
    public static boolean apply(ItemStack stack, Enchantment enchantment, int level) {
        if (stack == null || stack.getType().isAir() || stack.getEnchantmentLevel(enchantment) == level) {
            return false;
        }
        if (level <= 0) {
            // The hidden ENCHANTMENTS flag marks what this helper set: never strip a real (loot) enchantment.
            if (!isMarked(stack)) {
                return false;
            }
            stack.removeEnchantment(enchantment);
            if (stack.getEnchantments().isEmpty()) {
                unhideInTooltip(stack);
                stack.resetData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);
            }
        } else {
            stack.addUnsafeEnchantment(enchantment, level);
            hideInTooltip(stack);
            stack.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
        }
        return true;
    }

    private static boolean isMarked(ItemStack stack) {
        TooltipDisplay display = stack.getData(DataComponentTypes.TOOLTIP_DISPLAY);
        return display != null && display.hiddenComponents().contains(DataComponentTypes.ENCHANTMENTS);
    }

    private static void unhideInTooltip(ItemStack stack) {
        TooltipDisplay old = stack.getData(DataComponentTypes.TOOLTIP_DISPLAY);
        if (old == null) {
            return;
        }
        TooltipDisplay.Builder builder = TooltipDisplay.tooltipDisplay().hideTooltip(old.hideTooltip());
        for (var component : old.hiddenComponents()) {
            if (component != DataComponentTypes.ENCHANTMENTS) {
                builder.addHiddenComponents(component);
            }
        }
        stack.setData(DataComponentTypes.TOOLTIP_DISPLAY, builder.build());
    }

    private static void hideInTooltip(ItemStack stack) {
        TooltipDisplay old = stack.getData(DataComponentTypes.TOOLTIP_DISPLAY);
        TooltipDisplay.Builder builder = TooltipDisplay.tooltipDisplay();
        if (old != null) {
            builder.hideTooltip(old.hideTooltip()).hiddenComponents(old.hiddenComponents());
        }
        builder.addHiddenComponents(DataComponentTypes.ENCHANTMENTS);
        stack.setData(DataComponentTypes.TOOLTIP_DISPLAY, builder.build());
    }

    /** Puts the level of every binding on the pieces the player wears. */
    public void sync(Player player) {
        for (Map.Entry<String, Enchantment> binding : bindings.entrySet()) {
            Map<EquipmentSlot, Double> levels = effects.perPiece(player, binding.getKey());
            for (EquipmentSlot slot : ActiveEffects.ARMOR_SLOTS) {
                ItemStack piece = player.getInventory().getItem(slot);
                if (apply(piece, binding.getValue(), (int) Math.round(levels.getOrDefault(slot, 0.0)))) {
                    player.getInventory().setItem(slot, piece);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChanged(ActiveEffectsChangedEvent event) {
        sync(event.player());
    }

    /**
     * A Rune leaves a piece, worn or not: clear what this helper set on it, so an inert hidden enchantment can never
     * be copied by an anvil. A worn piece that still has a source is set again by {@link #sync}.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoadoutChange(LoadoutChangeEvent event) {
        LoadoutChange change = event.change();
        ItemStack gear = change.gear();
        if (gear == null || !change.isUninstall()) {
            return;
        }
        for (Enchantment enchantment : bindings.values()) {
            apply(gear, enchantment, 0);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmorChange(PlayerArmorChangeEvent event) {
        sync(event.getPlayer());
    }
}

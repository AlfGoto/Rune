package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRedrawer;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;

/**
 * Writes the {@link WeaponStats} of a Rune Tool on its stack as vanilla attributes. So the game itself hits that hard
 * and that fast, and its own "When in Main Hand" tooltip shows the same numbers.
 *
 * <p>It runs on every redraw (created, Rune installed or removed): the item is always up to date. Nothing else may
 * apply these two stats to a melee hit, or they would count twice.
 */
final class WeaponAttributes implements ItemRedrawer, Listener {

    /** The vanilla base of a player with an empty hand. The modifiers are added to it. */
    private static final double PLAYER_DAMAGE = 1;

    private static final double PLAYER_ATTACK_SPEED = 4;

    private final ItemRegistry items;
    private final ToolLoadout loadout;

    WeaponAttributes(ItemRegistry items, ToolLoadout loadout) {
        this.items = items;
        this.loadout = loadout;
    }

    /** An item made before this update has old attributes: bring the selected one up to date before it hits. */
    @EventHandler
    public void onHeld(PlayerItemHeldEvent event) {
        refresh(event.getPlayer().getInventory().getItem(event.getNewSlot()));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        refresh(player.getInventory().getItemInMainHand());
    }

    private void refresh(ItemStack stack) {
        if (stack != null) {
            items.of(stack).ifPresent(item -> redraw(stack, item));
        }
    }

    @Override
    public void redraw(ItemStack stack, RuneItem item) {
        // A bow-like weapon does not hit: its damage goes on the shot. A pickaxe (no attack stats) stays vanilla.
        items.toolStats(item)
                .filter(base -> !base.kind().isBowLike() && base.attackSpeed() > 0)
                .map(base -> WeaponStats.of(base, loadout.sources(stack)))
                .ifPresent(stats -> stack.setData(
                        DataComponentTypes.ATTRIBUTE_MODIFIERS,
                        ItemAttributeModifiers.itemAttributes()
                                .addModifier(
                                        Attribute.ATTACK_DAMAGE,
                                        modifier("attack_damage", stats.damage() - PLAYER_DAMAGE))
                                .addModifier(
                                        Attribute.ATTACK_SPEED,
                                        modifier("attack_speed", stats.attackSpeed() - PLAYER_ATTACK_SPEED))
                                .build()));
    }

    /**
     * Uses the vanilla base ids ({@code minecraft:base_attack_damage}, {@code minecraft:base_attack_speed}), like
     * vanilla tools: the tooltip then shows the full value ("1 Attack Damage") instead of a "+x" line, and a
     * modifier of 0 still gets its line (otherwise "When in Main Hand:" shows with nothing under it).
     */
    private static AttributeModifier modifier(String name, double amount) {
        return new AttributeModifier(
                NamespacedKey.minecraft("base_" + name),
                amount,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.MAINHAND);
    }
}

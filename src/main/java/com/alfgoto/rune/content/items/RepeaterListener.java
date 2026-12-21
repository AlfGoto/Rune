package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import io.papermc.paper.event.entity.EntityLoadCrossbowEvent;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Repeater: one reload loads several bolts, one per click (docs/jobs/combat-archery.md). The Trait effect
 * {@code repeater_bolts} is the number of bolts. When the crossbow is loaded, the extra bolts are counted on the item
 * (PDC, so a relog keeps them). After each shot the next bolt is loaded back in the same crossbow one tick later (the
 * server empties it after the event). Only the first bolt uses an arrow; the others are free and cannot be picked up
 * (no free bolts).
 */
final class RepeaterListener implements Listener {

    static final String EFFECT = RareArcheryWeaponsModule.BOLTS_EFFECT;

    private final Plugin plugin;
    private final ActiveEffects effects;
    /** On the crossbow item: bolts still to load back after the current shot. */
    private final NamespacedKey leftKey;
    /** On the crossbow item: the loaded bolt is an extra one (free). */
    private final NamespacedKey freeKey;

    RepeaterListener(Plugin plugin, ActiveEffects effects) {
        this.plugin = plugin;
        this.effects = effects;
        this.leftKey = new NamespacedKey(plugin, "repeater_left");
        this.freeKey = new NamespacedKey(plugin, "repeater_free");
    }

    /** A reload: the Repeater counts its extra bolts (bolts - 1). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLoad(EntityLoadCrossbowEvent event) {
        if (!(event.getEntity() instanceof Player player) || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        int bolts = (int) Stacking.total(EFFECT, effects.tool(player));
        ItemStack crossbow = event.getCrossbow();
        var meta = crossbow.getItemMeta();
        if (meta == null) {
            return;
        }
        meta.getPersistentDataContainer().remove(freeKey);
        if (bolts > 1) {
            meta.getPersistentDataContainer().set(leftKey, PersistentDataType.INTEGER, bolts - 1);
        } else {
            meta.getPersistentDataContainer().remove(leftKey);
        }
        crossbow.setItemMeta(meta);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        ItemStack weapon = event.getBow();
        if (!(event.getEntity() instanceof Player player)
                || weapon == null
                || weapon.getType() != Material.CROSSBOW
                || !(event.getProjectile() instanceof AbstractArrow arrow)) {
            return;
        }
        var data = weapon.getItemMeta().getPersistentDataContainer();
        Integer left = data.get(leftKey, PersistentDataType.INTEGER);
        if (left == null && !data.has(freeKey)) {
            return;
        }
        if (data.has(freeKey)) {
            arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        }
        EquipmentSlot hand = event.getHand();
        ItemStack consumable = event.getConsumable();
        ItemStack ammo = consumable != null && !consumable.getType().isAir()
                ? consumable.asOne() : new ItemStack(Material.ARROW);
        int remaining = left == null ? 0 : left;
        // The server empties the crossbow after this event: load the next bolt (or clean up) next tick.
        plugin.getServer().getScheduler().runTask(plugin, () -> reload(player, hand, remaining, ammo));
    }

    private void reload(Player player, EquipmentSlot hand, int left, ItemStack ammo) {
        ItemStack crossbow = player.getInventory().getItem(hand);
        if (crossbow.getType() != Material.CROSSBOW || !(crossbow.getItemMeta() instanceof CrossbowMeta meta)) {
            return;
        }
        var data = meta.getPersistentDataContainer();
        if (!data.has(leftKey) && !data.has(freeKey)) {
            return;
        }
        if (left > 0 && player.isOnline() && !player.isDead()) {
            meta.setChargedProjectiles(List.of(ammo));
            data.set(freeKey, PersistentDataType.BYTE, (byte) 1);
            if (left > 1) {
                data.set(leftKey, PersistentDataType.INTEGER, left - 1);
            } else {
                data.remove(leftKey);
            }
        } else {
            data.remove(leftKey);
            data.remove(freeKey);
        }
        crossbow.setItemMeta(meta);
        player.getInventory().setItem(hand, crossbow);
    }
}

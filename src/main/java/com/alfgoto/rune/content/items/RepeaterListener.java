package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import io.papermc.paper.event.entity.EntityLoadCrossbowEvent;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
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
 * Repeater: one reload loads several bolts or firework rockets, one per click (docs/jobs/combat-archery.md,
 * docs/jobs/combat-archery/repeater-fireworks.md). The Trait effect {@code repeater_bolts} is the number of shots. When
 * the crossbow is loaded, the extra shots are counted on the item (PDC, so a relog keeps them). After each shot a copy
 * of what was just shot is loaded back in the same crossbow one tick later (the server empties it after the event), so
 * bolts and rockets never mix. Only the first shot uses an item; the others are free, and a free bolt cannot be picked
 * up (no free bolts).
 */
final class RepeaterListener implements Listener {

    static final String EFFECT = RareArcheryWeaponsModule.BOLTS_EFFECT;

    private final Plugin plugin;
    private final ActiveEffects effects;
    /** On the crossbow item: shots still to load back after the current one. */
    private final NamespacedKey leftKey;
    /** On the crossbow item: what is loaded is an extra shot (free). */
    private final NamespacedKey freeKey;

    RepeaterListener(Plugin plugin, ActiveEffects effects) {
        this.plugin = plugin;
        this.effects = effects;
        this.leftKey = new NamespacedKey(plugin, "repeater_left");
        this.freeKey = new NamespacedKey(plugin, "repeater_free");
    }

    /** A reload: the Repeater counts its extra shots (bolts - 1). */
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
                || weapon.getType() != Material.CROSSBOW) {
            return;
        }
        Entity projectile = event.getProjectile();
        if (!(projectile instanceof AbstractArrow || projectile instanceof Firework)) {
            return;
        }
        var data = weapon.getItemMeta().getPersistentDataContainer();
        Integer left = data.get(leftKey, PersistentDataType.INTEGER);
        if (left == null && !data.has(freeKey)) {
            return;
        }
        if (data.has(freeKey) && projectile instanceof AbstractArrow arrow) {
            arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        }
        EquipmentSlot hand = event.getHand();
        ItemStack ammo = ammo(event.getConsumable(), projectile);
        int remaining = left == null ? 0 : left;
        // The server empties the crossbow after this event: load the next shot (or clean up) next tick.
        plugin.getServer().getScheduler().runTask(plugin, () -> reload(player, hand, remaining, ammo));
    }

    /** The item to load back: the one just shot, so a rocket keeps its stars and flight duration. */
    private static ItemStack ammo(ItemStack consumable, Entity projectile) {
        boolean given = consumable != null && !consumable.getType().isAir();
        if (!(projectile instanceof Firework rocket)) {
            return given ? consumable.asOne() : new ItemStack(Material.ARROW);
        }
        if (given && consumable.getType() == Material.FIREWORK_ROCKET) {
            return consumable.asOne();
        }
        // No rocket item in the event: rebuild it from the rocket that flies.
        ItemStack item = new ItemStack(Material.FIREWORK_ROCKET);
        item.setItemMeta(rocket.getFireworkMeta());
        return item;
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

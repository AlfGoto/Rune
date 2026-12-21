package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import io.papermc.paper.event.entity.EntityLoadCrossbowEvent;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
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
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Infinity: a Rune bow keeps the arrow with the stacked chance; a crossbow rolls when it is loaded (that is when
 * vanilla takes the arrow). A saved arrow (bow or crossbow) cannot be picked up (no free arrows). A laser shot fires no
 * arrow, so it never reaches this listener. Main hand only, like the other bow Runes.
 *
 * <p>A bow's arrow is <b>given back</b>, not spared: the server takes it from the inventory before
 * {@link EntityShootBowEvent}, and {@code setConsumeItem} / {@code setConsumeArrow} do nothing there (Paper marks both
 * "not currently functional"). A crossbow is different: {@link EntityLoadCrossbowEvent#setConsumeItem} works.
 */
public final class InfinityListener implements Listener {

    private final ItemRegistry items;
    private final ActiveEffects effects;
    /** On a loaded crossbow item: its bolt was saved by Infinity, so the shot bolt cannot be picked up. */
    private final NamespacedKey savedKey;

    public InfinityListener(Plugin plugin, ItemRegistry items, ActiveEffects effects) {
        this.items = items;
        this.effects = effects;
        this.savedKey = new NamespacedKey(plugin, "infinity_saved");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        ItemStack weapon = event.getBow();
        if (!(event.getEntity() instanceof Player shooter)
                || weapon == null
                || !(event.getProjectile() instanceof AbstractArrow arrow)) {
            return;
        }
        if (weapon.getType() == Material.CROSSBOW) {
            // The bolt was taken at load time: a saved load marks the crossbow, so the shot bolt is not a free pickup.
            ItemMeta meta = weapon.getItemMeta();
            if (meta != null && meta.getPersistentDataContainer().has(savedKey, PersistentDataType.BYTE)) {
                arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
                meta.getPersistentDataContainer().remove(savedKey);
                weapon.setItemMeta(meta);
            }
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND
                || !isRuneBowLike(weapon)
                || shooter.getGameMode() == GameMode.CREATIVE
                // The shot used no arrow (vanilla Infinity, extra Multishot arrows): nothing to give back.
                || arrow.getPickupStatus() == AbstractArrow.PickupStatus.CREATIVE_ONLY) {
            return;
        }
        ItemStack used = event.getConsumable();
        if (used == null || used.getType().isAir()) {
            return;
        }
        if (Infinity.saved(effects.tool(shooter), ThreadLocalRandom.current())) {
            giveBack(shooter, used);
            arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLoad(EntityLoadCrossbowEvent event) {
        if (!(event.getEntity() instanceof Player shooter)
                || event.getHand() != EquipmentSlot.HAND
                || !isRuneBowLike(event.getCrossbow())
                || !event.shouldConsumeItem()
                || shooter.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        if (Infinity.saved(effects.tool(shooter), ThreadLocalRandom.current())) {
            event.setConsumeItem(false);
            ItemStack crossbow = event.getCrossbow();
            ItemMeta meta = crossbow.getItemMeta();
            meta.getPersistentDataContainer().set(savedKey, PersistentDataType.BYTE, (byte) 1);
            crossbow.setItemMeta(meta);
        }
    }

    /**
     * Puts one {@code used} arrow back: on the offhand stack if it is the same arrow (vanilla shoots that one first),
     * else in the inventory. When the last offhand arrow was shot and the inventory is full, it goes back to the offhand.
     */
    static void giveBack(Player player, ItemStack used) {
        PlayerInventory inventory = player.getInventory();
        ItemStack arrow = used.asOne();
        ItemStack offhand = inventory.getItemInOffHand();
        if (offhand.isSimilar(arrow) && offhand.getAmount() < offhand.getMaxStackSize()) {
            inventory.setItemInOffHand(offhand.asQuantity(offhand.getAmount() + 1));
            return;
        }
        for (ItemStack left : inventory.addItem(arrow).values()) {
            if (inventory.getItemInOffHand().isEmpty()) {
                inventory.setItemInOffHand(left);
            } else {
                player.getWorld().dropItem(player.getLocation(), left);
            }
        }
    }

    private boolean isRuneBowLike(ItemStack weapon) {
        return weapon != null
                && items.of(weapon)
                        .flatMap(items::toolStats)
                        .filter(stats -> stats.kind().isBowLike())
                        .isPresent();
    }
}

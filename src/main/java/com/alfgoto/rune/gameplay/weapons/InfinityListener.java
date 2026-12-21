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
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Infinity: a Rune bow keeps the arrow with the stacked chance; a crossbow rolls when it is loaded (that is when
 * vanilla takes the arrow). A saved arrow (bow or crossbow) cannot be picked up (no free arrows). A laser shot fires no
 * arrow, so it never reaches this listener. Main hand only, like the other bow Runes.
 *
 * <p>Paper naming: on a shot, {@code setConsumeArrow} is the arrow; {@code setConsumeItem} is the bow's durability.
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
                || !event.getConsumeArrow()
                || shooter.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        if (Infinity.saved(effects.tool(shooter), ThreadLocalRandom.current())) {
            event.setConsumeArrow(false);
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

    private boolean isRuneBowLike(ItemStack weapon) {
        return weapon != null
                && items.of(weapon)
                        .flatMap(items::toolStats)
                        .filter(stats -> stats.kind().isBowLike())
                        .isPresent();
    }
}

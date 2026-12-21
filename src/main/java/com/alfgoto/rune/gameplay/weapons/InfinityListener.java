package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import io.papermc.paper.event.entity.EntityLoadCrossbowEvent;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Infinity: a Rune bow keeps the arrow with the stacked chance; a crossbow rolls when it is loaded (that is when
 * vanilla takes the arrow). A saved arrow from a bow cannot be picked up (no free arrows). A laser shot fires no
 * arrow, so it never reaches this listener. Main hand only, like the other bow Runes.
 */
public final class InfinityListener implements Listener {

    private final ItemRegistry items;
    private final ActiveEffects effects;

    public InfinityListener(ItemRegistry items, ActiveEffects effects) {
        this.items = items;
        this.effects = effects;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player shooter)
                || event.getHand() != EquipmentSlot.HAND
                || !isRuneBowLike(event.getBow())
                || !(event.getProjectile() instanceof AbstractArrow arrow)
                || !event.shouldConsumeItem()
                || shooter.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        if (Infinity.saved(effects.tool(shooter), ThreadLocalRandom.current())) {
            event.setConsumeItem(false);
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

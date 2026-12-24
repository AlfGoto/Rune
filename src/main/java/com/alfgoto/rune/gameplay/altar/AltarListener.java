package com.alfgoto.rune.gameplay.altar;

import com.alfgoto.rune.gameplay.combat.RewardlessMobs;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;

/** The events of the Cursed Altar: the right-click, the deaths, and what its mobs may never do. */
final class AltarListener implements Listener {

    private final CursedAltars altars;

    AltarListener(CursedAltars altars) {
        this.altars = altars;
    }

    @EventHandler
    public void onClick(PlayerInteractEntityEvent event) {
        if (!AltarModel.isAltar(event.getRightClicked())) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) {
            altars.of(event.getRightClicked()).ifPresent(altar -> altars.pay(altar, event.getPlayer()));
        }
    }

    /** First: no other listener sees loot of an altar mob. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(EntityDeathEvent event) {
        if (RewardlessMobs.isRewardless(event.getEntity())) {
            noLoot(event);
            altars.died(event.getEntity().getUniqueId());
        }
    }

    /** Last: nothing another listener added either. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeathLast(EntityDeathEvent event) {
        if (RewardlessMobs.isRewardless(event.getEntity())) {
            noLoot(event);
        }
    }

    private static void noLoot(EntityDeathEvent event) {
        event.getDrops().clear();
        event.setDroppedExp(0);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        altars.leave(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        altars.leave(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        altars.leave(event.getPlayer());
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        altars.unload(event.getChunk());
    }

    /** A player's dropped gear would be gone with the mob. */
    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        cancelFor(event.getEntity(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockChange(EntityChangeBlockEvent event) {
        cancelFor(event.getEntity(), event);
    }

    /** No burning at dawn; fire from players and lava still works. */
    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustEvent event) {
        if (!(event instanceof EntityCombustByEntityEvent) && !(event instanceof EntityCombustByBlockEvent)) {
            cancelFor(event.getEntity(), event);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        cancelFor(event.getEntity(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEvent event) {
        cancelFor(event.getEntity(), event);
    }

    private static void cancelFor(Entity entity, Cancellable event) {
        if (RewardlessMobs.isRewardless(entity)) {
            event.setCancelled(true);
        }
    }
}

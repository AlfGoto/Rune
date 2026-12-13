package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.Material;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

/** Light Step (D27): a player with the Rune on a piece never tramples farmland (jumping or landing). */
final class LightStepListener implements Listener {

    private final ActiveEffects effects;

    LightStepListener(ActiveEffects effects) {
        this.effects = effects;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onTrample(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL
                || event.getClickedBlock() == null
                || event.getClickedBlock().getType() != Material.FARMLAND
                || effects.total(event.getPlayer(), LightStepModule.ID) <= 0) {
            return;
        }
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setCancelled(true);
    }
}

package com.alfgoto.rune.gameplay.items;

import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Weapon Mastery (docs/jobs/combat-archery.md, Q34): every kill that gives Job XP counts for the weapon that made it,
 * for its {@link JobActionEvent#killShare share} of a full kill.
 */
public final class KillMasteryListener implements Listener {

    private final ToolMastery mastery;

    public KillMasteryListener(ToolMastery mastery) {
        this.mastery = mastery;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJobAction(JobActionEvent event) {
        ItemStack weapon = event.tool();
        if (event.mob() != null && weapon != null) {
            mastery.addKill(event.player().getInventory(), weapon, event.killShare());
        }
    }
}

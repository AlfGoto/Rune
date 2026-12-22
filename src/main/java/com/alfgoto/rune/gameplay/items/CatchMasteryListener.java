package com.alfgoto.rune.gameplay.items;

import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Rod Mastery (docs/jobs/fishing/rod-mastery.md): every catch in a Fishing Spot counts 1 for the rod that made it,
 * junk too. A vanilla rod has no Mastery.
 */
public final class CatchMasteryListener implements Listener {

    private final ToolMastery mastery;

    public CatchMasteryListener(ToolMastery mastery) {
        this.mastery = mastery;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJobAction(JobActionEvent event) {
        ItemStack rod = event.tool();
        if (event.caught() != null && rod != null) {
            mastery.add(rod, 1);
        }
    }
}

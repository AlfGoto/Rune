package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.finds.FindDroppedEvent;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** The sound and the particle of a Find that dropped. */
public final class FindFeedback implements Listener {

    @EventHandler
    public void onFind(FindDroppedEvent event) {
        Location at = event.at();
        at.getWorld().playSound(at, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.4f);
        at.getWorld().spawnParticle(Particle.END_ROD, at, 12, 0.3, 0.3, 0.3, 0.02);
    }
}

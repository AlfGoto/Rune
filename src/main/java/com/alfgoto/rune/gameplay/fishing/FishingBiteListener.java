package com.alfgoto.rune.gameplay.fishing;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;

/**
 * Outside a Fishing Spot, nothing ever bites. Inside one, fishing is vanilla. A bite that already started is left
 * alone, even if the spot disappears.
 */
final class FishingBiteListener implements Listener {

    private final FishingSpots spots;

    FishingBiteListener(FishingSpots spots) {
        this.spots = spots;
    }

    @EventHandler(ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        // LURED = the fish starts swimming to the bobber (its wake), BITE = it bites.
        PlayerFishEvent.State state = event.getState();
        if ((state == PlayerFishEvent.State.LURED || state == PlayerFishEvent.State.BITE)
                && spots.at(event.getHook().getLocation()).isEmpty()) {
            event.setCancelled(true);
        }
    }
}

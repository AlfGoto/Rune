package com.alfgoto.rune.gameplay.fishing;

import java.util.function.ToDoubleFunction;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;

/**
 * Shortens the wait for a bite when a line is cast: it scales the vanilla wait range of the hook, which the game
 * rolls again for each bite of that cast. The wait never drops under {@code minPercent} of vanilla, so a bite is
 * never instant. The time the fish then takes to swim to the bobber stays vanilla. No enchantment is put on the rod.
 */
final class BiteSpeedListener implements Listener {

    private final ToDoubleFunction<Player> biteSpeed;
    private final double minPercent;

    BiteSpeedListener(ToDoubleFunction<Player> biteSpeed, double minPercent) {
        this.biteSpeed = biteSpeed;
        this.minPercent = minPercent;
    }

    @EventHandler(ignoreCancelled = true)
    public void onCast(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.FISHING) {
            return;
        }
        double speed = biteSpeed.applyAsDouble(event.getPlayer());
        if (speed <= 0) {
            return;
        }
        double factor = Math.max(minPercent, 100 - speed) / 100;
        FishHook hook = event.getHook();
        int min = (int) Math.round(hook.getMinWaitTime() * factor);
        int max = (int) Math.round(hook.getMaxWaitTime() * factor);
        hook.setWaitTime(min, Math.max(min, max));
    }
}

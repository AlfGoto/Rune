package com.alfgoto.rune.gameplay.weapons;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * How full the attack bar was at a player's swing, from 0 to 1. The game empties the bar <b>before</b> it deals the
 * damage, so {@code player.getAttackCooldown()} is almost 0 in a damage event. This reads it when the swing starts.
 */
public final class SwingStrength implements Listener {

    private record Swing(UUID target, int tick, double strength) {}

    private final Map<UUID, Swing> swings = new HashMap<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PrePlayerAttackEntityEvent event) {
        if (event.willAttack()) {
            Player player = event.getPlayer();
            swings.put(player.getUniqueId(), new Swing(
                    event.getAttacked().getUniqueId(), Bukkit.getCurrentTick(), player.getAttackCooldown()));
        }
    }

    /** The strength of the swing that is hitting {@code target} right now; 1 when the hit is no swing (a throw, a zap). */
    public double of(Player player, Entity target) {
        return isSwing(player, target) ? swings.get(player.getUniqueId()).strength() : 1;
    }

    /** True when the player swung at {@code target} this tick: the damage comes from their arm, not from a Rune. */
    public boolean isSwing(Player player, Entity target) {
        Swing swing = swings.get(player.getUniqueId());
        return swing != null
                && swing.tick() == Bukkit.getCurrentTick()
                && swing.target().equals(target.getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        swings.remove(event.getPlayer().getUniqueId());
    }
}

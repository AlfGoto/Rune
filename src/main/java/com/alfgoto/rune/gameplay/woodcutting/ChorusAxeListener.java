package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.gameplay.places.PlaceDetector;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Chorus Axe, while it is in the main hand: Slow Falling in the End, and shulker bullets cannot make the
 * player levitate (anywhere).
 */
final class ChorusAxeListener implements Listener {

    static final String PLACE = "end";

    private final Plugin plugin;
    private final HeldAxe held;
    private final PlaceDetector places;
    /** Slow Falling length (from config). It is renewed every 10 ticks, so it never runs out while held. */
    private final int slowFallingTicks;
    private final Set<UUID> withSlowFalling = new HashSet<>();

    ChorusAxeListener(Plugin plugin, HeldAxe held, PlaceDetector places, int slowFallingTicks) {
        this.plugin = plugin;
        this.held = held;
        this.places = places;
        this.slowFallingTicks = slowFallingTicks;
    }

    /** Starts the repeating check (every 10 ticks). */
    void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
    }

    void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            slowFalling(player, places.isIn(player, PLACE) && held.value(player, AxeTraits.END_SLOW_FALLING) > 0);
        }
    }

    private void slowFalling(Player player, boolean on) {
        UUID id = player.getUniqueId();
        if (on) {
            PotionEffect current = player.getPotionEffect(PotionEffectType.SLOW_FALLING);
            // Never replace a longer Slow Falling (potion).
            if (current == null || current.getDuration() <= slowFallingTicks) {
                player.addPotionEffect(
                        new PotionEffect(PotionEffectType.SLOW_FALLING, slowFallingTicks, 0, true, false, true));
                withSlowFalling.add(id);
            }
        } else if (withSlowFalling.remove(id)) {
            PotionEffect current = player.getPotionEffect(PotionEffectType.SLOW_FALLING);
            if (current != null && current.getDuration() <= slowFallingTicks) {
                player.removePotionEffect(PotionEffectType.SLOW_FALLING);
            }
        }
    }

    /** Shulker bullets give Levitation as an attack effect: cancel it while the axe is held. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotion(EntityPotionEffectEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getCause() == EntityPotionEffectEvent.Cause.ATTACK
                && event.getNewEffect() != null
                && event.getNewEffect().getType().equals(PotionEffectType.LEVITATION)
                && held.value(player, AxeTraits.SHULKER_IMMUNITY) > 0) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        withSlowFalling.remove(event.getPlayer().getUniqueId());
    }
}

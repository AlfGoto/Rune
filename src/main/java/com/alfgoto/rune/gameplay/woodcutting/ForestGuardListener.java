package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.gameplay.places.PlaceDetector;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Grovewarden: while it is in the main hand and the player is in a forest Place, the player has Regeneration II and
 * Resistance I. The effects are renewed every 10 ticks, so they never flicker, and a stronger or longer effect
 * (potion, beacon) is never replaced.
 */
final class ForestGuardListener {

    /** The forest Places (ids in {@code CorePlaces}). */
    static final Set<String> FOREST_PLACES = Set.of(
            "taiga", "birch_forest", "dappled_forest", "jungle", "crimson_forest", "warped_forest", "cherry_grove",
            "pale_garden", "swamp");

    /** Effect length in ticks; a bit more than the 10 tick check so it never runs out. */
    private static final int TICKS = 60;

    private final Plugin plugin;
    private final HeldAxe held;
    private final PlaceDetector places;
    private final int regenerationAmplifier;
    private final int resistanceAmplifier;

    /** The levels are the config levels (1 = I, 2 = II). */
    ForestGuardListener(
            Plugin plugin, HeldAxe held, PlaceDetector places, int regenerationLevel, int resistanceLevel) {
        this.regenerationAmplifier = Math.max(0, regenerationLevel - 1);
        this.resistanceAmplifier = Math.max(0, resistanceLevel - 1);
        this.plugin = plugin;
        this.held = held;
        this.places = places;
    }

    /** Starts the repeating check (every 10 ticks). */
    void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
    }

    private void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (held.value(player, RelicTraits.FOREST_GUARD) > 0 && inForest(player)) {
                give(player, PotionEffectType.REGENERATION, regenerationAmplifier);
                give(player, PotionEffectType.RESISTANCE, resistanceAmplifier);
            }
        }
    }

    private boolean inForest(Player player) {
        return places.placesOf(player).stream().anyMatch(place -> FOREST_PLACES.contains(place.id()));
    }

    private static void give(Player player, PotionEffectType type, int amplifier) {
        PotionEffect current = player.getPotionEffect(type);
        if (current == null
                || current.getAmplifier() < amplifier
                || (current.getAmplifier() == amplifier && current.getDuration() < TICKS)) {
            player.addPotionEffect(new PotionEffect(type, TICKS, amplifier, true, false, true));
        }
    }
}

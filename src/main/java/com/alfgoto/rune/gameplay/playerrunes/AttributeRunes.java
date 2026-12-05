package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;

/**
 * Vitality (extra max health), Swiftness (faster movement), Growth and Shrink (player size): attribute
 * modifiers with their own keys, so they do not fight the held-tool move speed of {@code HeldTraits}.
 * They are set again a few times a second, on join and on respawn, so a changed Loadout or armor shows
 * at once and removing the Rune removes the modifier.
 * Lowering max health clamps the current health.
 */
public final class AttributeRunes implements Runnable, Listener {

    private final Plugin plugin;
    private final PlayerEffects effects;
    private final NamespacedKey vitalityKey;
    private final NamespacedKey swiftnessKey;
    private final NamespacedKey scaleKey;

    /** Lowest (-90%) and highest (+1500%, scale 16, the vanilla max of {@code Attribute.SCALE}) scale modifier. */
    static final double MIN_SCALE_MODIFIER = -0.9;

    static final double MAX_SCALE_MODIFIER = 15;

    public AttributeRunes(Plugin plugin, PlayerEffects effects) {
        this.plugin = plugin;
        this.effects = effects;
        this.vitalityKey = new NamespacedKey(plugin, "vitality");
        this.swiftnessKey = new NamespacedKey(plugin, "swiftness");
        this.scaleKey = new NamespacedKey(plugin, "scale");
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            apply(player);
        }
    }

    /** Sets the modifiers of {@code player} from the Runes they have now. */
    public void apply(Player player) {
        List<Stacking.Source> sources = effects.sources(player);
        double health = Math.max(0, Stacking.total(PlayerRuneIds.VITALITY, sources));
        double speed = Math.max(0, Stacking.total(PlayerRuneIds.SWIFTNESS, sources)) / 100;
        set(player.getAttribute(Attribute.MAX_HEALTH), vitalityKey, health, AttributeModifier.Operation.ADD_NUMBER);
        set(
                player.getAttribute(Attribute.MOVEMENT_SPEED),
                swiftnessKey,
                speed,
                AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        // Size: Growth minus Shrink, clamped.
        // Only the size changes (reach, step height, speed and jump do not follow).
        set(
                player.getAttribute(Attribute.SCALE),
                scaleKey,
                scaleModifier(sources),
                AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        if (max != null && player.getHealth() > max.getValue()) {
            player.setHealth(max.getValue());
        }
    }

    /** The size modifier {@code player} has now (0.3 = +30%): Growth minus Shrink, clamped. */
    public double scaleModifier(Player player) {
        return scaleModifier(effects.sources(player));
    }

    private static double scaleModifier(List<Stacking.Source> sources) {
        double growth = Stacking.total(PlayerRuneIds.GROWTH, sources);
        double shrink = Stacking.total(PlayerRuneIds.SHRINK, sources);
        return clampScale((growth - shrink) / 100);
    }

    /** The scale modifier (0.3 = +30%), kept between -90% and +1500%. */
    public static double clampScale(double modifier) {
        return Math.max(MIN_SCALE_MODIFIER, Math.min(MAX_SCALE_MODIFIER, modifier));
    }

    /** Removes all modifiers from every online player (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            set(player.getAttribute(Attribute.MAX_HEALTH), vitalityKey, 0, AttributeModifier.Operation.ADD_NUMBER);
            set(
                    player.getAttribute(Attribute.MOVEMENT_SPEED),
                    swiftnessKey,
                    0,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1);
            set(player.getAttribute(Attribute.SCALE), scaleKey, 0, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
            AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
            if (max != null && player.getHealth() > max.getValue()) {
                player.setHealth(max.getValue());
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        apply(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                apply(player);
            }
        });
    }

    /** Sets (or, with 0, removes) a transient modifier. Does nothing when it already has this amount. */
    private static void set(
            AttributeInstance attribute, NamespacedKey key, double amount, AttributeModifier.Operation operation) {
        if (attribute == null) {
            return;
        }
        AttributeModifier current = attribute.getModifier(key);
        if (current != null && current.getAmount() == amount) {
            return;
        }
        if (current != null) {
            attribute.removeModifier(key);
        }
        if (amount != 0) {
            attribute.addTransientModifier(new AttributeModifier(key, amount, operation));
        }
    }
}

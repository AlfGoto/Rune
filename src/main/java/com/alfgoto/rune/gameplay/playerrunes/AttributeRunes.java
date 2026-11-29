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
 * Vitality (extra max health) and Swiftness (faster movement): attribute modifiers with their own keys, so they
 * do not fight the held-tool move speed of {@code HeldTraits}. They are set again a few times a second, on
 * join and on respawn, so a changed Loadout or armor shows at once and removing the Rune removes the modifier.
 * Lowering max health clamps the current health.
 */
public final class AttributeRunes implements Runnable, Listener {

    private final Plugin plugin;
    private final PlayerEffects effects;
    private final NamespacedKey vitalityKey;
    private final NamespacedKey swiftnessKey;

    public AttributeRunes(Plugin plugin, PlayerEffects effects) {
        this.plugin = plugin;
        this.effects = effects;
        this.vitalityKey = new NamespacedKey(plugin, "vitality");
        this.swiftnessKey = new NamespacedKey(plugin, "swiftness");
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
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        if (max != null && player.getHealth() > max.getValue()) {
            player.setHealth(max.getValue());
        }
    }

    /** Removes both modifiers from every online player (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            set(player.getAttribute(Attribute.MAX_HEALTH), vitalityKey, 0, AttributeModifier.Operation.ADD_NUMBER);
            set(
                    player.getAttribute(Attribute.MOVEMENT_SPEED),
                    swiftnessKey,
                    0,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1);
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

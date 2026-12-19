package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;

/**
 * What the four Gale Traits do. Values are percents. Speed and jump are {@link AttributeLayers} layers (one per
 * Trait, so they stack with every other layer); fall damage is cut in a listener. A piece only counts while worn.
 */
final class GaleEffects implements Listener {

    static final String HELMET_SPEED = "gale_helmet_speed";
    static final String CHESTPLATE_FALL = "gale_chestplate_fall";
    static final String LEGGINGS_SPEED = "gale_leggings_speed";
    static final String BOOTS_JUMP = "gale_boots_jump";

    private final ActiveEffects effects;
    private final AttributeLayers layers;

    GaleEffects(ActiveEffects effects, AttributeLayers layers) {
        this.effects = effects;
        this.layers = layers;
    }

    void apply(Player player) {
        set(player, Attribute.MOVEMENT_SPEED, HELMET_SPEED);
        set(player, Attribute.MOVEMENT_SPEED, LEGGINGS_SPEED);
        set(player, Attribute.JUMP_STRENGTH, BOOTS_JUMP);
    }

    void clear(Player player) {
        layers.clear(player, Attribute.MOVEMENT_SPEED, HELMET_SPEED);
        layers.clear(player, Attribute.MOVEMENT_SPEED, LEGGINGS_SPEED);
        layers.clear(player, Attribute.JUMP_STRENGTH, BOOTS_JUMP);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL || !(event.getEntity() instanceof Player player)) {
            return;
        }
        double cut = Math.min(100, effects.total(player, CHESTPLATE_FALL));
        if (cut <= 0) {
            return;
        }
        if (cut >= 100) {
            event.setCancelled(true);
        } else {
            event.setDamage(event.getDamage() * (1 - cut / 100));
        }
    }

    private void set(Player player, Attribute attribute, String id) {
        double value = Math.max(0, effects.total(player, id)) / 100;
        layers.set(player, attribute, id, value, Operation.MULTIPLY_SCALAR_1);
    }
}

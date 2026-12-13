package com.alfgoto.rune.gameplay.danger;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

/** Hostile mobs get more health, damage and speed from the Danger Level where they spawn. Once, at spawn. */
final class MobBoostListener implements Listener {

    static final String EFFECT_ID = "danger_boost";

    private final DangerLevel danger;
    private final AttributeLayers layers;
    private final MobStats.Settings settings;

    MobBoostListener(DangerLevel danger, AttributeLayers layers, MobStats.Settings settings) {
        this.danger = danger;
        this.layers = layers;
        this.settings = settings;
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(mob instanceof Enemy) || mob instanceof Boss) {
            return;
        }
        double level = danger.at(mob.getLocation()).total();
        AttributeInstance speedAttr = mob.getAttribute(Attribute.MOVEMENT_SPEED);
        double speed = speedAttr == null ? 0 : speedAttr.getValue();
        MobStats.Boost boost = MobStats.boost(settings, level, speed);
        // One key per stat: set() replaces, so a second call never stacks.
        layers.set(mob, Attribute.MAX_HEALTH, EFFECT_ID, boost.health(), Operation.MULTIPLY_SCALAR_1);
        layers.set(mob, Attribute.ATTACK_DAMAGE, EFFECT_ID, boost.damage(), Operation.MULTIPLY_SCALAR_1);
        layers.set(mob, Attribute.MOVEMENT_SPEED, EFFECT_ID, boost.speed(), Operation.MULTIPLY_SCALAR_1);
        AttributeInstance health = mob.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) {
            mob.setHealth(health.getValue());
        }
    }
}

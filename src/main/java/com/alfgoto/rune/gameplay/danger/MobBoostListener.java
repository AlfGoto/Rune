package com.alfgoto.rune.gameplay.danger;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import java.util.Locale;
import java.util.function.DoubleSupplier;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

/** Hostile mobs get more health, damage and speed from the Danger Level where they spawn. Once, at spawn. */
final class MobBoostListener implements Listener {

    static final String EFFECT_ID = "danger_boost";

    private final DangerLevel danger;
    private final AttributeLayers layers;
    private final MobStats.Settings settings;
    private final MobTypes.Settings types;
    private final DoubleSupplier random;

    MobBoostListener(
            DangerLevel danger,
            AttributeLayers layers,
            MobStats.Settings settings,
            MobTypes.Settings types,
            DoubleSupplier random) {
        this.danger = danger;
        this.layers = layers;
        this.settings = settings;
        this.types = types;
        this.random = random;
    }

    /** D33: swaps a vanilla hostile for a mob of the table. One mob out, one mob in: the spawn count is unchanged. */
    private boolean swap(CreatureSpawnEvent event, LivingEntity mob, DangerLevel.Breakdown breakdown) {
        if (!(mob instanceof Monster) || mob.isInWater() || IgnoredMobs.isIgnored(mob)) {
            return false;
        }
        for (MobTypes.Entry entry : types.entries()) {
            if (entry.type().equalsIgnoreCase(mob.getType().name())) {
                return false; // Already a table mob: never swap twice.
            }
        }
        String type = MobTypes.pick(
                types, breakdown.dimension(), breakdown.total(), random.getAsDouble(), random.getAsDouble());
        if (type == null) {
            return false;
        }
        EntityType entityType;
        try {
            entityType = EntityType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return false;
        }
        event.setCancelled(true);
        NaturalSwap.run(() ->
                mob.getWorld().spawnEntity(mob.getLocation(), entityType, CreatureSpawnEvent.SpawnReason.CUSTOM));
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(mob instanceof Enemy) || mob instanceof Boss || IgnoredMobs.isIgnored(mob)) {
            return;
        }
        DangerLevel.Breakdown breakdown = danger.at(mob.getLocation());
        if (event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL && swap(event, mob, breakdown)) {
            return; // The replacement fires its own spawn event and gets its boost there.
        }
        double level = breakdown.total();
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

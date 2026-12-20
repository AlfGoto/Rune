package com.alfgoto.rune.gameplay.weapons;

import java.util.OptionalDouble;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * What a shot arrow remembers: the damage it deals (docs/jobs/combat-archery.md, "Base stats"). The data lives on the
 * arrow itself, so it survives a chunk unload. The weapon copy comes later, with the first Rune that needs it (Turret).
 */
public final class ShotWeapon {

    private final NamespacedKey damageKey;

    public ShotWeapon(Plugin plugin) {
        this.damageKey = new NamespacedKey(plugin, "shot_damage");
    }

    /** Makes {@code projectile} remember the {@code damage} it deals. */
    public void remember(Entity projectile, double damage) {
        projectile.getPersistentDataContainer().set(damageKey, PersistentDataType.DOUBLE, damage);
    }

    /** The damage {@code projectile} deals, or empty when it was not shot by a Rune weapon. */
    public OptionalDouble damageOf(Entity projectile) {
        Double damage = projectile.getPersistentDataContainer().get(damageKey, PersistentDataType.DOUBLE);
        return damage == null ? OptionalDouble.empty() : OptionalDouble.of(damage);
    }
}

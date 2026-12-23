package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.storage.ItemStackCodec;
import java.util.Optional;
import java.util.OptionalDouble;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * What a shot projectile remembers: the damage it deals (docs/jobs/combat-archery.md, "Base stats") and the weapon
 * that shot it ({@link #weaponOf}: arrows, bolts and the rockets of a Rune crossbow). The data lives on the projectile
 * itself, so it survives a chunk unload. The weapon copy is {@link WeaponCopy}.
 */
public final class ShotWeapon {

    private final NamespacedKey damageKey;
    private final NamespacedKey weaponKey;

    public ShotWeapon(Plugin plugin) {
        this.damageKey = new NamespacedKey(plugin, "shot_damage");
        this.weaponKey = new NamespacedKey(plugin, "shot_weapon");
    }

    /** Makes {@code rocket} remember a copy of the Rune crossbow that shot it (vanilla rockets keep no weapon). */
    public void rememberWeapon(Firework rocket, ItemStack weapon) {
        rocket.getPersistentDataContainer()
                .set(weaponKey, PersistentDataType.STRING, ItemStackCodec.encode(new ItemStack[] {weapon}));
    }

    /**
     * The weapon that shot {@code projectile}, as it was then: an arrow or bolt keeps it in vanilla, a Rune crossbow's
     * rocket through {@link #rememberWeapon}. Empty for anything else (a vanilla rocket, a gliding rocket).
     */
    public Optional<ItemStack> weaponOf(Entity projectile) {
        if (projectile instanceof AbstractArrow arrow) {
            return Optional.ofNullable(arrow.getWeapon()).filter(weapon -> !weapon.getType().isAir());
        }
        if (projectile instanceof Firework) {
            String stored = projectile.getPersistentDataContainer().get(weaponKey, PersistentDataType.STRING);
            return Optional.ofNullable(stored).map(text -> ItemStackCodec.decode(text)[0]);
        }
        return Optional.empty();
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

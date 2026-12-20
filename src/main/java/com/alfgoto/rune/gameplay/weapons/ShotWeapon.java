package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.storage.ItemStackCodec;
import java.util.Optional;
import java.util.OptionalDouble;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * What a shot arrow remembers: the weapon that shot it and the damage it deals (docs/jobs/combat-archery.md, "Bow-like
 * family"). Effects follow the shot by reading the weapon here (its Runes are on the stack). The data lives on the
 * arrow itself, so it survives a chunk unload.
 */
public final class ShotWeapon {

    private final NamespacedKey weaponKey;
    private final NamespacedKey damageKey;

    public ShotWeapon(Plugin plugin) {
        this.weaponKey = new NamespacedKey(plugin, "shot_weapon");
        this.damageKey = new NamespacedKey(plugin, "shot_damage");
    }

    /** Makes {@code projectile} remember {@code weapon} (a copy is kept) and the {@code damage} it deals. */
    public void remember(Entity projectile, ItemStack weapon, double damage) {
        PersistentDataContainer data = projectile.getPersistentDataContainer();
        data.set(weaponKey, PersistentDataType.STRING, ItemStackCodec.encode(new ItemStack[] {weapon.clone()}));
        data.set(damageKey, PersistentDataType.DOUBLE, damage);
    }

    /** The weapon that shot {@code projectile}, or empty when it was not shot by a Rune weapon. */
    public Optional<ItemStack> weaponOf(Entity projectile) {
        String text = projectile.getPersistentDataContainer().get(weaponKey, PersistentDataType.STRING);
        if (text == null) {
            return Optional.empty();
        }
        ItemStack[] items = ItemStackCodec.decode(text);
        return items.length == 0 ? Optional.empty() : Optional.of(items[0]);
    }

    /** The damage {@code projectile} deals, or empty when it was not shot by a Rune weapon. */
    public OptionalDouble damageOf(Entity projectile) {
        Double damage = projectile.getPersistentDataContainer().get(damageKey, PersistentDataType.DOUBLE);
        return damage == null ? OptionalDouble.empty() : OptionalDouble.of(damage);
    }
}

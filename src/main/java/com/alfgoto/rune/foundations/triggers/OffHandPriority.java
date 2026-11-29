package com.alfgoto.rune.foundations.triggers;

import java.util.Set;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * The vanilla items that have their own right-click use. With one of them in the off-hand, a right-click fires no
 * skill and vanilla is left alone. This is the one place to extend the list; Rune items (Cache, Blueprint) are
 * added with {@link Triggers#addOffHandItem}.
 */
final class OffHandPriority {

    private static final Set<Material> OTHERS = Set.of(
            Material.SHIELD, Material.BOW, Material.CROSSBOW, Material.TRIDENT, Material.FISHING_ROD,
            Material.POTION, Material.SPLASH_POTION, Material.LINGERING_POTION,
            Material.BUCKET, Material.MILK_BUCKET, Material.WATER_BUCKET, Material.LAVA_BUCKET, Material.POWDER_SNOW_BUCKET,
            Material.AXOLOTL_BUCKET, Material.COD_BUCKET, Material.SALMON_BUCKET,
            Material.PUFFERFISH_BUCKET, Material.TROPICAL_FISH_BUCKET, Material.TADPOLE_BUCKET,
            Material.ENDER_PEARL, Material.ENDER_EYE, Material.SNOWBALL, Material.EGG, Material.WIND_CHARGE,
            Material.FIREWORK_ROCKET, Material.BONE_MEAL, Material.FLINT_AND_STEEL, Material.FIRE_CHARGE,
            Material.SPYGLASS, Material.GOAT_HORN, Material.MAP, Material.EXPERIENCE_BOTTLE);

    private OffHandPriority() {}

    static boolean hasOwnUse(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        Material type = item.getType();
        return type.isBlock() || type.isEdible() || OTHERS.contains(type);
    }
}

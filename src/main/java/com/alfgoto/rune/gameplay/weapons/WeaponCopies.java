package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.Optional;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The shared weapon copy service (docs/architecture.md, "weapon copy"). It takes a {@link WeaponCopy} of the weapon a
 * player holds and makes a copy hit a mob "as the player", with the weapon's damage and every effect.
 *
 * <p>A copy hit is a normal damage by the player, so every effect that listens to hits (Wither, Smite, Bane of
 * Arthropods, kill XP) works on it. Its damage % is already in {@link WeaponCopy#hitDamage()}: {@link #isCopyHit()}
 * tells {@link WeaponDamageListener} not to multiply it a second time with the damage % of the weapon in the hand.
 */
public final class WeaponCopies {

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private boolean hitting;

    public WeaponCopies(ItemRegistry items, ActiveEffects effects) {
        this.items = items;
        this.effects = effects;
    }

    /** A copy of {@code tool} (the weapon in the main hand of {@code player}), or empty when it is not a Rune weapon. */
    public Optional<WeaponCopy> copyOf(Player player, ItemStack tool) {
        return items.of(tool).flatMap(items::toolStats).filter(stats -> stats.damage() > 0).map(stats -> {
            ItemStack single = tool.clone();
            single.setAmount(1);
            return new WeaponCopy(single, isSwordLike(stats), stats.damage(), stats.attackSpeed(), effects.tool(player));
        });
    }

    /** Makes the copy hit {@code target} as {@code owner}, with the damage of the weapon and its effects. */
    public void hit(WeaponCopy copy, Player owner, LivingEntity target) {
        hitting = true;
        try {
            target.damage(copy.hitDamage(), owner);
        } finally {
            hitting = false;
        }
    }

    /** True while {@link #hit} runs: that damage already has its damage %. */
    public boolean isCopyHit() {
        return hitting;
    }

    private static boolean isSwordLike(ToolStats stats) {
        ToolKind kind = stats.kind();
        return kind == ToolKind.SWORD || kind == ToolKind.DAGGER || kind == ToolKind.AXE;
    }
}

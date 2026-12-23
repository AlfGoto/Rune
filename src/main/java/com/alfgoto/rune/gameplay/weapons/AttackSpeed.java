package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * The shared Attack Speed model (docs/jobs/combat-archery.md, Q5 / Q26 / Q27).
 *
 * <p>Every weapon has a base in full-power actions per second (see {@link ToolStats#attackSpeed()}). The
 * {@code attack_speed} effect is a %, and it multiplies that base: 1 x +40% = 1.4. The total of a weapon is in
 * {@link WeaponStats}. How it reaches the game:
 *
 * <ul>
 *   <li>sword-like (sword, dagger, axe): the vanilla attack speed attribute of the item itself
 *       ({@link WeaponAttributes}). Nothing is added on the player, or it would count twice;
 *   <li>bow and crossbow: (here) while the player draws or reloads, the use timer runs {@code multiplier} times as fast, so
 *       the full draw and the reload come sooner (bonus) or later (a negative total, like the Longbow);
 *   <li>trident: the attribute for its hits, and the charge of its throw like a bow's draw.
 * </ul>
 *
 * Other features that act on their own clock (Turret, Allay, Laser cooldown) read
 * {@link WeaponStats#attackSpeed()}.
 */
public final class AttackSpeed implements Listener {

    /** The effect id of the Attack Speed Rune. */
    public static final String EFFECT = "attack_speed";

    private final ItemRegistry items;
    /** Use ticks owed to each player drawing a bow-like weapon (the fraction that did not fill a tick yet). */
    private final Map<UUID, Double> owed = new ConcurrentHashMap<>();

    public AttackSpeed(ItemRegistry items) {
        this.items = items;
    }

    /** The multiplier of a base for a total of {@code percent} (40 gives 1.4). Never below 0. */
    public static double multiplier(double percent) {
        return Math.max(0, 1 + percent / 100);
    }

    /** The actions per second of a weapon with {@code base} and a {@code percent} bonus. */
    public static double perSecond(double base, double percent) {
        return base * multiplier(percent);
    }

    /**
     * How many whole use ticks to add (multiplier above 1) or give back (below 1) this tick, given {@code owedBefore}.
     * Returns the whole ticks and the fraction left (so 1.4 gives 0.4 each tick: one extra tick every 2.5 ticks).
     */
    static double[] extraTicks(double owedBefore, double multiplier) {
        double total = owedBefore + Math.abs(multiplier - 1);
        double whole = Math.floor(total);
        return new double[] {whole, total - whole};
    }

    /** One beat (every tick): speeds up or slows down the draw, reload or throw charge of the weapon in the main hand. */
    public void tick(Player player, ActiveEffects effects) {
        Optional<ToolKind> kind = items.of(player.getInventory().getItemInMainHand())
                .flatMap(items::toolStats)
                .map(ToolStats::kind);
        // A trident's throw is charged like a bow is drawn.
        boolean charged = kind.filter(k -> k.isBowLike() || k == ToolKind.TRIDENT).isPresent();
        double percent = charged ? Stacking.total(EFFECT, effects.tool(player)) : 0;
        if (percent != 0 && player.isHandRaised() && player.getActiveItemHand() == EquipmentSlot.HAND) {
            changeUseSpeed(player, multiplier(percent));
        } else {
            owed.remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        owed.remove(event.getPlayer().getUniqueId());
    }

    private void changeUseSpeed(Player player, double multiplier) {
        double[] extra = extraTicks(owed.getOrDefault(player.getUniqueId(), 0.0), multiplier);
        owed.put(player.getUniqueId(), extra[1]);
        int whole = (int) extra[0];
        if (whole <= 0) {
            return;
        }
        if (multiplier > 1) {
            player.setActiveItemRemainingTime(Math.max(1, player.getActiveItemRemainingTime() - whole));
        } else if (player.getActiveItemUsedTime() > whole) {
            // Never give back more time than the draw has used.
            player.setActiveItemRemainingTime(player.getActiveItemRemainingTime() + whole);
        }
    }

    /** Forgets every draw in progress (on shutdown). */
    public void clear() {
        owed.clear();
    }
}

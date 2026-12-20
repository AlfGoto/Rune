package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

/**
 * The shared Attack Speed model (docs/jobs/combat-archery.md, Q5 / Q26 / Q27).
 *
 * <p>Every weapon has a base in full-power actions per second (see {@link ToolStats#attackSpeed()}). The
 * {@code attack_speed} effect is a %, and it multiplies that base: 1 x +40% = 1.4. Here it is applied to the weapon
 * in the main hand:
 *
 * <ul>
 *   <li>sword-like (sword, dagger, axe): one {@link AttributeLayers} layer on the vanilla attack speed, so the attack
 *       cooldown refills faster;
 *   <li>bow and crossbow: while the player draws or reloads, the use timer runs {@code multiplier} times faster, so the
 *       full draw and the reload come sooner.
 * </ul>
 *
 * Other features that act on their own clock (Turret, Allay, Laser cooldown) read {@link #multiplier(double)} on the
 * weapon's {@code attack_speed} total.
 */
public final class AttackSpeed implements Listener {

    /** The effect id of the Attack Speed Rune. */
    public static final String EFFECT = "attack_speed";

    static final String LAYER = "attack_speed";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final AttributeLayers layers;
    /** Extra use ticks owed to each player drawing a bow-like weapon (the fraction that did not fill a tick yet). */
    private final Map<UUID, Double> owed = new ConcurrentHashMap<>();

    public AttackSpeed(Plugin plugin, ItemRegistry items) {
        this.plugin = plugin;
        this.items = items;
        this.layers = new AttributeLayers(plugin);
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
     * How many whole use ticks to add this tick, given the extra {@code owedBefore} and the multiplier. Returns the
     * whole ticks and the fraction left (so 1.4 gives 0.4 each tick: one extra tick every 2.5 ticks).
     */
    static double[] extraTicks(double owedBefore, double multiplier) {
        double total = owedBefore + Math.max(0, multiplier - 1);
        double whole = Math.floor(total);
        return new double[] {whole, total - whole};
    }

    /** One beat (every tick): applies the Attack Speed of the weapon in the main hand. */
    public void tick(Player player, ActiveEffects effects) {
        Optional<ToolKind> kind = items.of(player.getInventory().getItemInMainHand())
                .flatMap(items::toolStats)
                .map(ToolStats::kind);
        double percent = kind.isPresent() ? Stacking.total(EFFECT, effects.tool(player)) : 0;
        boolean melee = kind.filter(AttackSpeed::isMelee).isPresent();
        if (melee) {
            layers.set(
                    player,
                    Attribute.ATTACK_SPEED,
                    LAYER,
                    percent / 100,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        } else {
            layers.clear(player, Attribute.ATTACK_SPEED, LAYER);
        }
        if (kind.filter(ToolKind::isBowLike).isPresent()
                && percent > 0
                && player.isHandRaised()
                && player.getActiveItemHand() == org.bukkit.inventory.EquipmentSlot.HAND) {
            speedUpUse(player, multiplier(percent));
        } else {
            owed.remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        owed.remove(event.getPlayer().getUniqueId());
    }

    private void speedUpUse(Player player, double multiplier) {
        double[] extra = extraTicks(owed.getOrDefault(player.getUniqueId(), 0.0), multiplier);
        owed.put(player.getUniqueId(), extra[1]);
        int whole = (int) extra[0];
        if (whole > 0) {
            player.setActiveItemRemainingTime(Math.max(1, player.getActiveItemRemainingTime() - whole));
        }
    }

    private static boolean isMelee(ToolKind kind) {
        return kind == ToolKind.SWORD || kind == ToolKind.DAGGER || kind == ToolKind.AXE;
    }

    /** Removes every layer (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            layers.clear(player, Attribute.ATTACK_SPEED, LAYER);
        }
        owed.clear();
    }
}

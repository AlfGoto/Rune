package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Mining speed Runes (Efficiency, Deepstride). Content registers, for each speed effect id, the rule
 * that says when it applies (always, below a depth). The value per Rank is the effect's value,
 * in percent. Every effect that applies adds up (Stacking).
 */
public final class SpeedBonuses {

    /** A curse malus in % on the mining speed: applied last, it multiplies the result. */
    public static final String CURSE = "mining_speed_curse";

    private final ActiveEffects active;
    private Consumer<Player> reapply = player -> {};
    private final Map<String, BiPredicate<Player, Block>> rules = new LinkedHashMap<>();
    private final Map<String, ValueRule> valueRules = new LinkedHashMap<>();

    /**
     * A speed effect whose bonus depends on the value of each installed source (its Rank): Deepstride.
     * Gives the speed in percent for one source, or 0 when it does not apply.
     */
    @FunctionalInterface
    public interface ValueRule {
        double percent(Player player, Block block, double value);
    }

    public SpeedBonuses(ActiveEffects active) {
        this.active = active;
    }

    /** Declares {@code effectId} as a speed effect that applies when {@code applies} is true. */
    public void register(String effectId, BiPredicate<Player, Block> applies) {
        if (valueRules.containsKey(effectId) || rules.putIfAbsent(effectId, applies) != null) {
            throw new IllegalArgumentException("Speed effect already registered: " + effectId);
        }
    }

    /**
     * Declares {@code effectId} as a speed effect decided for each source by its value. Each source adds
     * what {@code rule} gives (Stacking).
     */
    public void registerByValue(String effectId, ValueRule rule) {
        if (rules.containsKey(effectId) || valueRules.putIfAbsent(effectId, rule) != null) {
            throw new IllegalArgumentException("Speed effect already registered: " + effectId);
        }
    }

    /** A live bonus or curse changed on {@code player}: applies it again to the block they are mining. */
    public void refresh(Player player) {
        reapply.accept(player);
    }

    void onRefresh(Consumer<Player> reapply) {
        this.reapply = reapply;
    }

    /** What the curses of the tool in the player's hand leave of the mining speed (1 = no curse). */
    public double curseFactor(Player player) {
        return Stacking.curseFactor(CURSE, active.tool(player));
    }

    /** The total speed bonus in percent (0 = none) of the Runes on the tool in the player's hand, for this block. */
    public double percent(Player player, Block block) {
        List<Stacking.Source> sources = active.tool(player);
        Set<String> ids = new LinkedHashSet<>();
        for (Stacking.Source source : sources) {
            ids.add(source.effectId());
        }
        double total = 0;
        for (Stacking.Source source : sources) {
            ValueRule valueRule = valueRules.get(source.effectId());
            if (valueRule != null) {
                total += valueRule.percent(player, block, source.value());
            }
        }
        for (String id : ids) {
            BiPredicate<Player, Block> rule = rules.get(id);
            if (rule != null && rule.test(player, block)) {
                total += Stacking.total(id, sources);
            }
        }
        return total;
    }
}

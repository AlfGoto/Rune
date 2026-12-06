package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Mining speed Runes (Haste, Specialist, Affinity). Content registers, for each speed effect id, the rule
 * that says when it applies (always, on one ore, in one Place). The value per Rank is the effect's value,
 * in percent. Every effect that applies adds up (Stacking).
 */
public final class SpeedBonuses {

    private final ToolLoadout loadout;
    private final Map<String, BiPredicate<Player, Block>> rules = new LinkedHashMap<>();
    private final Map<String, ValueRule> valueRules = new LinkedHashMap<>();
    /** Affinity effect ids: speed on diggers, +1 drop chance on a hoe (see {@link #hoeDropPercent}). */
    private final Set<String> affinityIds = new LinkedHashSet<>();

    /**
     * A speed effect whose bonus depends on the value of each installed source (its Rank): Deepstride.
     * Gives the speed in percent for one source, or 0 when it does not apply.
     */
    @FunctionalInterface
    public interface ValueRule {
        double percent(Player player, Block block, double value);
    }

    public SpeedBonuses(ToolLoadout loadout) {
        this.loadout = loadout;
    }

    /** Declares {@code effectId} as a speed effect that applies when {@code applies} is true. */
    public void register(String effectId, BiPredicate<Player, Block> applies) {
        if (valueRules.containsKey(effectId) || rules.putIfAbsent(effectId, applies) != null) {
            throw new IllegalArgumentException("Speed effect already registered: " + effectId);
        }
    }

    /**
     * Declares an Affinity effect: mining speed while {@code applies} on a pickaxe, axe or shovel, and on a hoe
     * a chance of +1 drop while {@code applies} (no speed: it means nothing on instant crops).
     */
    public void registerAffinity(String effectId, BiPredicate<Player, Block> applies) {
        register(effectId, applies);
        affinityIds.add(effectId);
    }

    /**
     * The total chance in percent of +1 drop that the Affinity Runes and Traits of {@code tool} give for this
     * block. 0 when the tool is not a hoe or no Affinity applies here.
     */
    public double hoeDropPercent(ItemStack tool, Player player, Block block) {
        if (!isHoe(tool)) {
            return 0;
        }
        List<Stacking.Source> sources = loadout.sources(tool, player);
        double total = 0;
        for (String id : affinityIds) {
            if (rules.get(id).test(player, block)) {
                total += Stacking.total(id, sources);
            }
        }
        return total;
    }

    private boolean isHoe(ItemStack tool) {
        return loadout.stats(tool).map(stats -> stats.kind() == ToolKind.HOE).orElse(false);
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

    /** The total speed bonus in percent (0 = none) of the Runes installed on {@code tool}, for this block. */
    public double percent(ItemStack tool, Player player, Block block) {
        List<Stacking.Source> sources = loadout.sources(tool, player);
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
        boolean hoe = isHoe(tool);
        for (String id : ids) {
            if (hoe && affinityIds.contains(id)) {
                continue; // a hoe's Affinity gives drops, not speed
            }
            BiPredicate<Player, Block> rule = rules.get(id);
            if (rule != null && rule.test(player, block)) {
                total += Stacking.total(id, sources);
            }
        }
        return total;
    }
}

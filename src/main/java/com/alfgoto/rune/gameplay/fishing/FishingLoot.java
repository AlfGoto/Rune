package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.LootRoller;
import com.alfgoto.rune.gameplay.rewards.LootTable;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * What a catch in a Fishing Spot gives ({@code docs/jobs/fishing.md}, "Loot"). Content modules fill it.
 *
 * <p>A catch rolls twice: first the {@link Kind}, with the odds of {@code fishing.loot.kinds}, then one entry of that
 * kind. Luck only shifts the second roll: it brings rarer entries, and never changes the share of a kind. A kind with
 * nothing available leaves its share to the others.
 */
public final class FishingLoot {

    /** The kinds of catch. */
    public enum Kind {
        FISH,
        USEFUL,
        RUNES,
        JUNK,
        FINDS,
        BLUEPRINTS,
        /** Relics that are fished up ({@link FishedRelic}). */
        RELICS;

        /** The config key of this kind, e.g. {@code fish}. */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final LootRoller roller;
    private final Map<Kind, Double> odds;
    private final Map<Kind, List<LootTable.Entry>> entries = new EnumMap<>(Kind.class);
    private final List<ToDoubleFunction<Player>> luckBonuses = new ArrayList<>();
    private final List<ToDoubleFunction<Location>> spotLuckBonuses = new ArrayList<>();

    FishingLoot(LootRoller roller, Map<Kind, Double> odds) {
        this.roller = roller;
        this.odds = new EnumMap<>(odds);
    }

    /** Adds one entry to a kind. {@code weight} is relative to the other entries of the same kind. */
    public void add(Kind kind, Reward reward, double weight, Rarity rarity) {
        entries.computeIfAbsent(kind, k -> new ArrayList<>()).add(new LootTable.Entry(reward, weight, rarity));
    }

    /** Adds a bonus to a player's luck ({@code 0.1} = +10%). */
    public void addLuckBonus(ToDoubleFunction<Player> bonus) {
        luckBonuses.add(bonus);
    }

    /** Adds a luck bonus that comes from where the bobber is (a Golden Spot): it helps every player there. */
    public void addSpotLuckBonus(ToDoubleFunction<Location> bonus) {
        spotLuckBonuses.add(bonus);
    }

    /** The luck of a catch with the bobber there: the player's own bonuses, plus those of the place. */
    public double luck(Player player, Location bobber) {
        return luck(player)
                + spotLuckBonuses.stream().mapToDouble(bonus -> bonus.applyAsDouble(bobber)).sum();
    }

    /** The entries of a kind, in the order they were added. */
    public List<LootTable.Entry> entries(Kind kind) {
        return List.copyOf(entries.getOrDefault(kind, List.of()));
    }

    /** Every luck bonus of this player, added up. 0 with none. */
    public double luck(Player player) {
        return Math.max(0, luckBonuses.stream().mapToDouble(bonus -> bonus.applyAsDouble(player)).sum());
    }

    /** One catch. It gives nothing: empty only when no entry at all is available. */
    public Optional<Drop> roll(UUID player, double luck, RandomGenerator random) {
        return roll(player, luck, random, Set.of());
    }

    /** One catch with nothing of the {@code skipped} kinds: their share goes to the other kinds. */
    public Optional<Drop> roll(UUID player, double luck, RandomGenerator random, Set<Kind> skipped) {
        RollContext context = RollContext.of(player, Rarity.COMMON).withLuck(luck);
        LootTable.Builder kinds = LootTable.builder("fishing");
        boolean empty = true;
        for (Kind kind : Kind.values()) {
            double weight = odds.getOrDefault(kind, 0.0);
            if (weight > 0 && entries.containsKey(kind) && !skipped.contains(kind)) {
                // Every kind is "Common" in this table, so luck never changes the share of a kind.
                kinds.add(new KindReward(table(kind)), weight, Rarity.COMMON);
                empty = false;
            }
        }
        return empty ? Optional.empty() : roller.rollOne(kinds.build(), context, random);
    }

    private LootTable table(Kind kind) {
        LootTable.Builder builder = LootTable.builder("fishing_" + kind.id());
        entries.get(kind).forEach(entry -> builder.add(entry.reward(), entry.baseWeight(), entry.rarity()));
        return builder.build();
    }

    /** One entry of a kind's table. */
    private final class KindReward implements Reward {
        private final LootTable table;

        private KindReward(LootTable table) {
            this.table = table;
        }

        @Override
        public boolean available(RollContext context) {
            return table.entries().stream().anyMatch(entry -> roller.weight(entry, context) > 0);
        }

        @Override
        public Drop roll(RollContext context, RandomGenerator random) {
            return roller.rollOne(table, context, random).orElseThrow();
        }
    }
}

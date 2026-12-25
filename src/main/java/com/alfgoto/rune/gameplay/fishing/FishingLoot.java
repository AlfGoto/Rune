package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.LootRoller;
import com.alfgoto.rune.gameplay.rewards.LootTable;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What a catch in a Fishing Spot gives ({@code docs/jobs/fishing.md}, "Loot"). Content modules fill it.
 *
 * <p>A catch rolls twice: first the {@link Kind}, with the odds of {@code fishing.loot.kinds}, then one entry of that
 * kind. Only the entries of the spot's {@link SpotFamily} count. Luck only shifts the second roll: it brings rarer
 * entries, and never changes the share of a kind. A kind with nothing available leaves its share to the others.
 *
 * <p>The place of the bobber (a Golden Spot) may change the odds of the kinds ({@link #addSpotKindFactor}): fish then
 * take or give the difference, so the total stays the same.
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

    /** An entry and the spot families it comes from. */
    private record Listed(LootTable.Entry entry, Set<SpotFamily> families) {}

    /** One reel-in brings 3 catches at most: the first one and these. */
    private static final int MAX_EXTRA_CATCHES = 2;

    private final List<ToDoubleFunction<Player>> extraCatchChances = new ArrayList<>();
    private final List<ToIntFunction<Player>> sureExtraCatches = new ArrayList<>();
    private final LootRoller roller;
    private final Map<Kind, Double> odds;
    private final Map<Kind, List<Listed>> entries = new EnumMap<>(Kind.class);
    private final List<ToDoubleFunction<Player>> luckBonuses = new ArrayList<>();
    private final List<ToDoubleFunction<Location>> spotLuckBonuses = new ArrayList<>();
    private final Map<SpotFamily, List<ToDoubleFunction<Player>>> familyLuckBonuses = new EnumMap<>(SpotFamily.class);
    private final List<ToDoubleBiFunction<Location, Kind>> spotKindFactors = new ArrayList<>();

    FishingLoot(LootRoller roller, Map<Kind, Double> odds) {
        this.roller = roller;
        this.odds = new EnumMap<>(odds);
    }

    /**
     * Adds one entry to a kind, fished in every spot family. {@code weight} is relative to the other entries of the
     * same kind. Not for fish: a fish says where it lives.
     */
    public void add(Kind kind, Reward reward, double weight, Rarity rarity) {
        if (kind == Kind.FISH) {
            throw new IllegalArgumentException("A fish must say its spot families");
        }
        add(kind, reward, weight, rarity, EnumSet.allOf(SpotFamily.class));
    }

    /** Adds one entry to a kind, only fished in the spots of these families. */
    public void add(Kind kind, Reward reward, double weight, Rarity rarity, Set<SpotFamily> families) {
        entries.computeIfAbsent(kind, k -> new ArrayList<>())
                .add(new Listed(new LootTable.Entry(reward, weight, rarity), Set.copyOf(families)));
    }

    /** Adds a bonus to a player's luck ({@code 0.1} = +10%). */
    public void addLuckBonus(ToDoubleFunction<Player> bonus) {
        luckBonuses.add(bonus);
    }

    /** Adds a luck bonus that comes from where the bobber is (a Golden Spot): it helps every player there. */
    public void addSpotLuckBonus(ToDoubleFunction<Location> bonus) {
        spotLuckBonuses.add(bonus);
    }

    /** Adds a chance of an extra catch for a player, in percent. */
    public void addExtraCatchChance(ToDoubleFunction<Player> percent) {
        extraCatchChances.add(percent);
    }

    /**
     * How many catches one reel-in adds to the first one. The chances add up, and each full 100% is a sure
     * extra catch ({@link Stacking#rolls}), up to 2. Sure extra catches ({@link #addSureExtraCatches}) come on top. Each extra catch is one more {@link #roll}.
     */
    public int extraCatches(Player player, RandomGenerator random) {
        double percent = extraCatchChances.stream()
                .mapToDouble(chance -> chance.applyAsDouble(player))
                .sum();
        int sure = sureExtraCatches.stream().mapToInt(count -> count.applyAsInt(player)).sum();
        return Math.min(MAX_EXTRA_CATCHES, Stacking.rolls(percent, random::nextDouble)) + sure;
    }

    /** Adds extra catches that always come, on top of the chances and over their cap (Greed). */
    public void addSureExtraCatches(ToIntFunction<Player> count) {
        sureExtraCatches.add(count);
    }

    /** Adds a player's luck bonus that only counts in the spots of one family (the Magma rods, in lava). */
    public void addFamilyLuckBonus(SpotFamily family, ToDoubleFunction<Player> bonus) {
        familyLuckBonuses.computeIfAbsent(family, f -> new ArrayList<>()).add(bonus);
    }

    /**
     * Multiplies the odds of a kind for the catches of a place ({@code 2} = twice as often, {@code 0} = never, {@code 1}
     * = no change). {@link Kind#FISH} takes or gives the difference, so its own factor is not used.
     */
    public void addSpotKindFactor(ToDoubleBiFunction<Location, Kind> factor) {
        spotKindFactors.add(factor);
    }

    /** The luck of a catch with the bobber there: the player's own bonuses, plus those of the place. */
    public double luck(Player player, Location bobber) {
        return luck(player)
                + spotLuckBonuses.stream().mapToDouble(bonus -> bonus.applyAsDouble(bobber)).sum();
    }

    /** The luck of a catch in a spot of this family: {@link #luck(Player, Location)} plus the family's bonuses. */
    public double luck(Player player, Location bobber, SpotFamily family) {
        return luck(player, bobber)
                + familyLuckBonuses.getOrDefault(family, List.of()).stream()
                        .mapToDouble(bonus -> bonus.applyAsDouble(player))
                        .sum();
    }

    /** The entries of a kind, whatever their families, in the order they were added. */
    public List<LootTable.Entry> entries(Kind kind) {
        return entries.getOrDefault(kind, List.of()).stream().map(Listed::entry).toList();
    }

    /** Every luck bonus of this player, added up. 0 with none. */
    public double luck(Player player) {
        return Math.max(0, luckBonuses.stream().mapToDouble(bonus -> bonus.applyAsDouble(player)).sum());
    }

    /** One catch in a spot of this family, with no place bonus. */
    public Optional<Drop> roll(UUID player, SpotFamily family, double luck, RandomGenerator random) {
        return roll(player, family, luck, null, random);
    }

    /**
     * One catch in a spot of this family with the bobber there. It gives nothing: empty only when no entry at all is
     * available.
     */
    public Optional<Drop> roll(
            UUID player, SpotFamily family, double luck, @Nullable Location bobber, RandomGenerator random) {
        RollContext context = RollContext.of(player, Rarity.COMMON).withLuck(luck);
        Map<Kind, KindReward> rewards = new EnumMap<>(Kind.class);
        for (Kind kind : Kind.values()) {
            List<LootTable.Entry> here = entries.getOrDefault(kind, List.of()).stream()
                    .filter(listed -> listed.families().contains(family))
                    .map(Listed::entry)
                    .toList();
            if (odds.getOrDefault(kind, 0.0) > 0 && !here.isEmpty()) {
                KindReward reward = new KindReward(table(kind, here));
                if (reward.available(context)) {
                    rewards.put(kind, reward);
                }
            }
        }
        LootTable.Builder kinds = LootTable.builder("fishing");
        boolean empty = true;
        for (Map.Entry<Kind, Double> share : shares(rewards.keySet(), bobber).entrySet()) {
            if (share.getValue() > 0) {
                // Every kind is "Common" in this table, so luck never changes the share of a kind.
                kinds.add(rewards.get(share.getKey()), share.getValue(), Rarity.COMMON);
                empty = false;
            }
        }
        return empty ? Optional.empty() : roller.rollOne(kinds.build(), context, random);
    }

    /** The weight of each of these kinds for a catch with the bobber there. */
    private Map<Kind, Double> shares(Set<Kind> available, @Nullable Location bobber) {
        Map<Kind, Double> shares = new EnumMap<>(Kind.class);
        double total = 0;
        double others = 0;
        for (Kind kind : available) {
            double normal = odds.get(kind);
            double share = normal;
            if (bobber != null) {
                for (ToDoubleBiFunction<Location, Kind> factor : spotKindFactors) {
                    share *= factor.applyAsDouble(bobber, kind);
                }
            }
            shares.put(kind, share);
            total += normal;
            if (kind != Kind.FISH) {
                others += share;
            }
        }
        if (shares.containsKey(Kind.FISH)) {
            shares.put(Kind.FISH, Math.max(0, total - others));
        }
        return shares;
    }

    private static LootTable table(Kind kind, List<LootTable.Entry> here) {
        LootTable.Builder builder = LootTable.builder("fishing_" + kind.id());
        here.forEach(entry -> builder.add(entry.reward(), entry.baseWeight(), entry.rarity()));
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

package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemReward;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.text.Rarity;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffectType;

/**
 * The fish that have a size. Content adds each kind of fish once: it becomes one item per {@link FishSize} (so the
 * same kind and size stack), each with its place in the fishing loot. The item keeps its vanilla material, so it is
 * still a normal fish for vanilla uses ({@code docs/jobs/fishing/fish-sizes.md}). Each one also has a cooked item,
 * which gives the effect of its kind when eaten ({@code docs/jobs/fishing/cooked-fish.md}).
 */
public final class SizedFish {

    /** One kind of fish in one size. */
    public record Fish(String kind, FishSize size) {

        /** E.g. {@code small_cod}. */
        public String itemId() {
            return size.id() + "_" + kind;
        }

        /** E.g. {@code small_cooked_cod}. */
        public String cookedItemId() {
            return size.id() + "_cooked_" + kind;
        }
    }

    /** How strong the effect of a cooked fish of one Rarity is. */
    public record Strength(int level, int seconds) {}

    /** What eating a cooked fish gives. {@code level} starts at 1. */
    public record Meal(PotionEffectType effect, boolean hasLevels, int level, int seconds) {}

    /** The effects with no useful level: a better Rarity only makes them longer. */
    private static final Set<String> NO_LEVEL =
            Set.of("night_vision", "water_breathing", "fire_resistance", "slow_falling", "dolphins_grace");

    private final ItemRegistry items;
    private final FishingLoot loot;
    private final Map<FishSize, Double> odds;
    private final Map<Rarity, Strength> strengths;
    private final Map<String, Fish> byItemId = new LinkedHashMap<>();
    private final Map<String, Fish> byCookedId = new HashMap<>();
    private final Map<String, PotionEffectType> effects = new HashMap<>();

    SizedFish(ItemRegistry items, FishingLoot loot, Map<FishSize, Double> odds, Map<Rarity, Strength> strengths) {
        this.items = items;
        this.loot = loot;
        this.odds = new EnumMap<>(odds);
        this.strengths = new EnumMap<>(strengths);
    }

    /**
     * Adds a kind of fish.
     *
     * @param kind its id, also the name of its item model in the pack ({@code cooked_<kind>} once cooked)
     * @param material the vanilla item it is
     * @param weight how often it comes, against the other kinds of fish
     * @param families the only spot families it is fished in
     * @param effect what it gives once cooked and eaten
     */
    public void add(String kind, Material material, double weight, Set<SpotFamily> families, PotionEffectType effect) {
        effects.put(kind, effect);
        // A cooked salmon stays a salmon; every other fish is a cooked cod for vanilla.
        Material cooked = material == Material.SALMON ? Material.COOKED_SALMON : Material.COOKED_COD;
        for (FishSize size : FishSize.values()) {
            Fish fish = new Fish(kind, size);
            items.register(new RuneItem(fish.itemId(), size.rarity(), material, kind));
            byItemId.put(fish.itemId(), fish);
            items.register(new RuneItem(fish.cookedItemId(), size.rarity(), cooked, "cooked_" + kind));
            byCookedId.put(fish.cookedItemId(), fish);
            double share = weight * odds.getOrDefault(size, 0.0);
            if (share > 0) {
                ItemReward reward = new ItemReward(items, fish.itemId(), 1, 1);
                loot.add(FishingLoot.Kind.FISH, reward, share, size.rarity(), families);
            }
        }
    }

    /** The fish this item id is, or empty when it is not a raw sized fish. */
    public Optional<Fish> of(String itemId) {
        return Optional.ofNullable(byItemId.get(itemId));
    }

    /** The fish this item id is the cooked item of, or empty. */
    public Optional<Fish> cookedOf(String itemId) {
        return Optional.ofNullable(byCookedId.get(itemId));
    }

    /** Every kind of fish in every size. */
    public Collection<Fish> all() {
        return Collections.unmodifiableCollection(byItemId.values());
    }

    /** What eating {@code fish} gives once it is cooked. */
    public Meal meal(Fish fish) {
        PotionEffectType effect = effects.get(fish.kind());
        Strength strength = strengths.get(fish.size().rarity());
        boolean hasLevels = !NO_LEVEL.contains(effect.getKey().getKey());
        return new Meal(effect, hasLevels, hasLevels ? strength.level() : 1, strength.seconds());
    }
}

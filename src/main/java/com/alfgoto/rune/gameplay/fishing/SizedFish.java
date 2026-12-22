package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemReward;
import com.alfgoto.rune.gameplay.items.RuneItem;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;

/**
 * The fish that have a size. Content adds each kind of fish once: it becomes one item per {@link FishSize} (so the
 * same kind and size stack), each with its place in the fishing loot. The item keeps its vanilla material, so it is
 * still a normal fish for vanilla uses ({@code docs/jobs/fishing/fish-sizes.md}).
 */
public final class SizedFish {

    /** One kind of fish in one size. */
    public record Fish(String kind, FishSize size) {

        /** E.g. {@code small_cod}. */
        public String itemId() {
            return size.id() + "_" + kind;
        }
    }

    private final ItemRegistry items;
    private final FishingLoot loot;
    private final Map<FishSize, Double> odds;
    private final Map<String, Fish> byItemId = new HashMap<>();

    SizedFish(ItemRegistry items, FishingLoot loot, Map<FishSize, Double> odds) {
        this.items = items;
        this.loot = loot;
        this.odds = new EnumMap<>(odds);
    }

    /**
     * Adds a kind of fish.
     *
     * @param kind its id, also the name of its item model in the pack
     * @param material the vanilla item it is
     * @param weight how often it comes, against the other kinds of fish
     * @param families the only spot families it is fished in
     */
    public void add(String kind, Material material, double weight, Set<SpotFamily> families) {
        for (FishSize size : FishSize.values()) {
            Fish fish = new Fish(kind, size);
            items.register(new RuneItem(fish.itemId(), size.rarity(), material, kind));
            byItemId.put(fish.itemId(), fish);
            double share = weight * odds.getOrDefault(size, 0.0);
            if (share > 0) {
                ItemReward reward = new ItemReward(items, fish.itemId(), 1, 1);
                loot.add(FishingLoot.Kind.FISH, reward, share, size.rarity(), families);
            }
        }
    }

    /** The fish this item id is, or empty when it is not a sized fish. */
    public Optional<Fish> of(String itemId) {
        return Optional.ofNullable(byItemId.get(itemId));
    }
}

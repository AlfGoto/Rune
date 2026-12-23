package com.alfgoto.rune.content.rewards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.fishing.FishSize;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.SizedFish;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.text.Text;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Fish sizes (docs/jobs/fishing/fish-sizes.md). */
class SizedFishTest {

    private static final Map<String, Material> KINDS = Map.of(
            "cod", Material.COD,
            "salmon", Material.SALMON,
            "pufferfish", Material.PUFFERFISH,
            "tropical_fish", Material.TROPICAL_FISH,
            "tuna", Material.COD,
            "flying_fish", Material.COD,
            "sailfish", Material.COD,
            "glowfin", Material.COD,
            "crystal_blindfish", Material.COD,
            "mosscarp", Material.COD);
    private static final int ROLLS = 100_000;

    private FishingLoot loot;
    private ItemRegistry items;
    private SizedFish fish;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        loot = plugin.context().get(FishingLoot.class);
        items = plugin.context().get(ItemRegistry.class);
        fish = plugin.context().get(SizedFish.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack create(String id) {
        return items.create(items.get(id), 1);
    }

    /** The share (%) of each size among the fish of {@code ROLLS} seeded catches. */
    private Map<FishSize, Double> sizes(double luck) {
        Random random = new Random(42);
        Map<FishSize, Integer> counts = new EnumMap<>(FishSize.class);
        for (int i = 0; i < ROLLS; i++) {
            ItemStack stack = loot.roll(UUID.randomUUID(), SpotFamily.OCEAN, luck, random).orElseThrow().icon();
            items.of(stack)
                    .flatMap(item -> fish.of(item.id()))
                    .ifPresent(found -> counts.merge(found.size(), 1, Integer::sum));
        }
        double total = counts.values().stream().mapToInt(Integer::intValue).sum();
        Map<FishSize, Double> shares = new EnumMap<>(FishSize.class);
        counts.forEach((size, count) -> shares.put(size, 100 * count / total));
        return shares;
    }

    @Test
    void everyCatchRollsASizeAndGiantIsVeryRare() {
        Map<FishSize, Double> shares = sizes(0);
        assertEquals(60, shares.get(FishSize.SMALL), 1);
        assertEquals(27, shares.get(FishSize.MEDIUM), 1);
        assertEquals(10, shares.get(FishSize.BIG), 0.5);
        assertEquals(2.5, shares.get(FishSize.HUGE), 0.3);
        assertEquals(0.5, shares.get(FishSize.GIANT), 0.15);
    }

    @Test
    void luckBringsBiggerFish() {
        assertTrue(sizes(0.5).get(FishSize.GIANT) > 2 * sizes(0).get(FishSize.GIANT));
    }

    @Test
    void theSameKindAndSizeStackAndNothingElseDoes() {
        List<String> ids = KINDS.keySet().stream()
                .flatMap(kind -> Arrays.stream(FishSize.values()).map(size -> new SizedFish.Fish(kind, size)))
                .map(SizedFish.Fish::itemId)
                .toList();
        for (String id : ids) {
            for (String other : ids) {
                assertEquals(id.equals(other), create(id).isSimilar(create(other)), id + " / " + other);
            }
        }
        assertFalse(create("small_cod").isSimilar(new ItemStack(Material.COD)));
    }

    @Test
    void aFishIsItsVanillaItemWithItsRarityAndSizeShown() {
        KINDS.forEach((kind, material) -> {
            for (FishSize size : FishSize.values()) {
                RuneItem item = items.get(size.id() + "_" + kind);
                ItemStack stack = create(item.id());
                assertEquals(material, stack.getType());
                assertEquals(size.rarity(), item.rarity());
                assertEquals(size.rarity().color(), stack.getItemMeta().itemName().color());
                List<Component> lore = stack.getItemMeta().lore();
                assertEquals(2, lore.size());
                assertEquals(Text.rarityLine(size.rarity()).decoration(TextDecoration.ITALIC, false), lore.get(0));
                assertEquals(
                        "Size: " + size.englishName(), PlainTextComponentSerializer.plainText().serialize(lore.get(1)));
            }
        });
    }
}

package com.alfgoto.rune.content.rewards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.registry.TestContent;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.generator.BlockPopulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Rod Blueprints in the fishing loot and the Swift rods (docs/jobs/fishing/rod-blueprints.md, swift-rods.md). */
class RodBlueprintTest {

    private static final List<String> SWIFT = List.of("reed_rod", "minnow_rod", "kingfisher_rod", "stormreel_rod");
    private static final int ROLLS = 50_000;

    private PlayerMock player;
    private RunePlugin plugin;
    private FishingLoot loot;
    private Blueprints blueprints;
    private ItemRegistry items;
    private RecipeBook book;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        loot = plugin.context().get(FishingLoot.class);
        blueprints = plugin.context().get(Blueprints.class);
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** The Blueprint ids fished in many catches, one entry per Blueprint caught. */
    private List<String> fished(double luck) {
        Random random = new Random(5);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < ROLLS; i++) {
            Drop drop = loot.roll(player.getUniqueId(), SpotFamily.OCEAN, luck, random).orElseThrow();
            blueprints.idOf(drop.icon()).ifPresent(ids::add);
        }
        return ids;
    }

    private void unlock(String id) {
        assertTrue(blueprints.unlock(player, blueprints.find(id).orElseThrow()));
    }

    private List<CraftingRecipe> rodRecipes() {
        return book.all().stream()
                .filter(recipe -> !TestContent.isTest(recipe.id()))
                .filter(recipe -> items.get(recipe.result()).toolSpec().map(ToolSpec::kind).orElse(null)
                        == ToolKind.FISHING_ROD)
                .toList();
    }

    @Test
    void oneCatchInAHundredIsARodBlueprintAndBetterRaritiesAreRarer() {
        List<String> ids = fished(0);
        assertEquals(1, 100.0 * ids.size() / ROLLS, 0.2);
        Set<String> rods = rodRecipes().stream().map(CraftingRecipe::id).collect(Collectors.toSet());
        assertTrue(rods.containsAll(ids), ids.toString());
        Map<Rarity, Integer> counts = new EnumMap<>(Rarity.class);
        ids.forEach(id -> counts.merge(blueprints.rarityOf(id), 1, Integer::sum));
        assertTrue(counts.get(Rarity.COMMON) > counts.get(Rarity.UNCOMMON), counts.toString());
        assertTrue(counts.get(Rarity.UNCOMMON) > counts.get(Rarity.RARE), counts.toString());
        assertTrue(counts.get(Rarity.RARE) > counts.getOrDefault(Rarity.EPIC, 0), counts.toString());
    }

    @Test
    void anUnlockedBlueprintIsNeverRolledAgain() {
        unlock("reed_rod");
        unlock("kingfisher_rod");
        // A lot of luck, so that the rare ones come often.
        Set<String> seen = fished(20).stream().collect(Collectors.toSet());
        assertFalse(seen.contains("reed_rod"), seen.toString());
        assertFalse(seen.contains("kingfisher_rod"), seen.toString());
        assertTrue(seen.containsAll(Set.of("minnow_rod", "stormreel_rod")), seen.toString());
        // With every rod Blueprint, the share goes to the other loot: fished() would throw on an empty roll.
        rodRecipes().stream()
                .map(CraftingRecipe::id)
                .filter(id -> !blueprints.isUnlocked(player.getUniqueId(), id))
                .forEach(this::unlock);
        assertEquals(List.of(), fished(0));
    }

    @Test
    void noRodIsUnlockedByAJobLevel() {
        List<CraftingRecipe> recipes = rodRecipes();
        assertTrue(recipes.size() >= SWIFT.size());
        for (CraftingRecipe recipe : recipes) {
            assertTrue(recipe.blueprint(), recipe.id());
            assertTrue(blueprints.find(recipe.id()).isPresent(), recipe.id());
        }
    }

    @Test
    void aBlueprintHasTheRarityOfItsRod() {
        assertEquals(Rarity.COMMON, blueprints.rarityOf("reed_rod"));
        assertEquals(Rarity.UNCOMMON, blueprints.rarityOf("minnow_rod"));
        assertEquals(Rarity.RARE, blueprints.rarityOf("kingfisher_rod"));
        assertEquals(Rarity.EPIC, blueprints.rarityOf("stormreel_rod"));
        Blueprint reed = blueprints.find("reed_rod").orElseThrow();
        assertEquals(
                Rarity.COMMON.color(),
                blueprints.create(reed).getItemMeta().itemName().color());
    }

    @Test
    void eachSwiftRodIsFasterAndUpgradesTheOneBefore() {
        double before = 0;
        String previous = null;
        for (String id : SWIFT) {
            double speed = plugin.context().config().traitNumber(id, "bite_speed_percent");
            assertTrue(speed > before, id);
            before = speed;
            CraftingRecipe recipe = book.find(id).orElseThrow();
            if (previous != null) {
                String parent = previous;
                assertTrue(
                        recipe.ingredients().values().stream()
                                .anyMatch(each -> each.isRune() && each.itemId().equals(parent)),
                        id);
            }
            previous = id;
        }
    }
}

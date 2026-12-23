package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Lucky rods (docs/jobs/fishing/lucky-rods.md). */
class LuckyRodsTest {

    private static final List<String> LUCKY = List.of("clover_rod", "charm_rod", "pearl_rod", "moonlit_rod");
    private static final List<Rarity> RARITIES = List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC);
    private static final int ROLLS = 20_000;

    private RunePlugin plugin;
    private PlayerMock player;
    private FishingLoot loot;
    private ItemRegistry items;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
        loot = plugin.context().get(FishingLoot.class);
        items = plugin.context().get(ItemRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack hold(String id) {
        player.getInventory().setItemInMainHand(items.create(items.get(id), 1));
        return player.getInventory().getItemInMainHand();
    }

    private double trait(String id) {
        return plugin.context().config().traitNumber(id, "fishing_luck_percent");
    }

    /** Catches that are Uncommon or better, out of many, with that luck. */
    private long betterThanCommon(double luck) {
        Random random = new Random(7);
        long count = 0;
        for (int i = 0; i < ROLLS; i++) {
            if (loot.roll(player.getUniqueId(), SpotFamily.OCEAN, luck, random).orElseThrow().rarity()
                    != Rarity.COMMON) {
                count++;
            }
        }
        return count;
    }

    @Test
    void eachRodIsLuckierThanTheOneBefore() {
        double before = 0;
        for (String id : LUCKY) {
            hold(id);
            double luck = loot.luck(player);
            assertEquals(trait(id) / 100, luck, 1e-9, id);
            assertTrue(luck > before, id);
            before = luck;
        }
    }

    @Test
    void theTraitShiftsTheOdds() {
        hold("moonlit_rod");
        long lucky = betterThanCommon(loot.luck(player));
        long vanilla = betterThanCommon(0);
        assertTrue(lucky > vanilla * 1.2, lucky + " against " + vanilla);
    }

    @Test
    void theTraitStacksWithLuckOfTheSea() {
        ItemStack rod = hold("moonlit_rod");
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context()
                        .get(ToolLoadout.class)
                        .install(rod, plugin.context().get(RuneRegistry.class).find("luck_of_the_sea").orElseThrow(), 5));
        player.getInventory().setItemInMainHand(rod);
        assertEquals(trait("moonlit_rod") / 100 + 0.5, loot.luck(player), 1e-9);
    }

    @Test
    void eachRodNeedsItsBlueprintAndUpgradesTheOneBefore() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        Blueprints blueprints = plugin.context().get(Blueprints.class);
        String previous = null;
        for (int i = 0; i < LUCKY.size(); i++) {
            String id = LUCKY.get(i);
            CraftingRecipe recipe = book.find(id).orElseThrow();
            assertTrue(recipe.blueprint(), id);
            assertEquals(RARITIES.get(i), blueprints.rarityOf(id), id);
            Set<String> parts = recipe.ingredients().values().stream()
                    .filter(each -> each.isRune())
                    .map(each -> each.itemId())
                    .collect(Collectors.toSet());
            if (previous != null) {
                assertTrue(parts.contains(previous), id);
            }
            if (RARITIES.get(i).compareTo(Rarity.RARE) >= 0) {
                assertTrue(parts.containsAll(Set.of("black_pearl", "glowing_scale")), id);
            }
            previous = id;
        }
    }
}

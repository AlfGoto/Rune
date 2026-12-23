package com.alfgoto.rune.content.rewards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Cooked fish (docs/jobs/fishing/cooked-fish.md). */
class CookedFishTest {

    private static final List<String> KINDS = List.of(
            "cod", "salmon", "pufferfish", "tropical_fish",
            "tuna", "flying_fish", "sailfish", "glowfin", "crystal_blindfish", "mosscarp",
            "magma_fish", "ghostray", "bone_pike");
    private static final List<String> SIZES = List.of("small", "medium", "big", "huge", "giant");

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit reports what it lacks by SKIPPING the test, so keep this setup: the player joins before the
        // plugin loads (no getVirtualHost for the pack join listener), in a world that has populators (Custom ores).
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
        server.getScheduler().performOneTick();
        items = plugin.context().get(ItemRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack create(String id) {
        return items.create(items.get(id), 1);
    }

    private String idOf(ItemStack stack) {
        return items.of(stack).orElseThrow().id();
    }

    private PotionEffect eat(ItemStack stack, PotionEffectType type) {
        player.removePotionEffect(type);
        server.getPluginManager().callEvent(new PlayerItemConsumeEvent(player, stack, EquipmentSlot.HAND));
        return player.getPotionEffect(type);
    }

    @Test
    void everyFishCooksIntoItsOwnKindAndSizeInTheThreeBlocks() {
        for (String kind : KINDS) {
            for (String size : SIZES) {
                String raw = size + "_" + kind;
                String cooked = size + "_cooked_" + kind;
                for (String block : List.of("furnace_", "smoker_", "campfire_")) {
                    CookingRecipe<?> recipe =
                            (CookingRecipe<?>) server.getRecipe(new NamespacedKey(plugin, block + cooked));
                    assertNotNull(recipe, block + cooked);
                    assertEquals(cooked, idOf(recipe.getResult()));
                    RecipeChoice.ExactChoice input = (RecipeChoice.ExactChoice) recipe.getInputChoice();
                    assertEquals(raw, idOf(input.getChoices().getFirst()));
                }
                assertEquals(items.get(raw).rarity(), items.get(cooked).rarity());
            }
        }
    }

    /** A block can keep using the vanilla recipe, which only knows "salmon". */
    @Test
    void aVanillaRecipeResultIsReplaced() {
        Block block = player.getWorld().getBlockAt(0, 64, 0);
        BlockCookEvent event =
                new BlockCookEvent(block, create("big_salmon"), new ItemStack(Material.COOKED_SALMON));
        server.getPluginManager().callEvent(event);
        assertEquals("big_cooked_salmon", idOf(event.getResult()));

        BlockCookEvent vanilla =
                new BlockCookEvent(block, new ItemStack(Material.SALMON), new ItemStack(Material.COOKED_SALMON));
        server.getPluginManager().callEvent(vanilla);
        assertTrue(items.of(vanilla.getResult()).isEmpty());
    }

    @Test
    void theKindPicksTheEffectAndTheRarityTheStrength() {
        int[] levels = {1, 1, 2, 2, 3};
        int[] seconds = {30, 90, 120, 300, 600};
        for (int i = 0; i < SIZES.size(); i++) {
            String size = SIZES.get(i);
            assertEffect(eat(create(size + "_cooked_cod"), PotionEffectType.REGENERATION), levels[i], seconds[i]);
            assertEffect(eat(create(size + "_cooked_salmon"), PotionEffectType.SPEED), levels[i], seconds[i]);
            assertEffect(eat(create(size + "_cooked_pufferfish"), PotionEffectType.RESISTANCE), levels[i], seconds[i]);
            // Water Breathing has no useful level: it only gets longer.
            assertEffect(
                    eat(create(size + "_cooked_tropical_fish"), PotionEffectType.WATER_BREATHING), 1, seconds[i]);
            assertEffect(eat(create(size + "_cooked_tuna"), PotionEffectType.STRENGTH), levels[i], seconds[i]);
            assertEffect(eat(create(size + "_cooked_flying_fish"), PotionEffectType.JUMP_BOOST), levels[i], seconds[i]);
            assertEffect(eat(create(size + "_cooked_sailfish"), PotionEffectType.DOLPHINS_GRACE), 1, seconds[i]);
            assertEffect(eat(create(size + "_cooked_glowfin"), PotionEffectType.NIGHT_VISION), 1, seconds[i]);
            assertEffect(eat(create(size + "_cooked_crystal_blindfish"), PotionEffectType.HASTE), levels[i], seconds[i]);
            assertEffect(eat(create(size + "_cooked_mosscarp"), PotionEffectType.ABSORPTION), levels[i], seconds[i]);
        }
    }

    @Test
    void theNetherFishGiveTheirOwnEffects() {
        int[] levels = {1, 1, 2, 2, 3};
        int[] seconds = {30, 90, 120, 300, 600};
        for (int i = 0; i < SIZES.size(); i++) {
            String size = SIZES.get(i);
            // Fire Resistance and Slow Falling have no useful level: they only get longer.
            assertEffect(eat(create(size + "_cooked_magma_fish"), PotionEffectType.FIRE_RESISTANCE), 1, seconds[i]);
            assertEffect(eat(create(size + "_cooked_ghostray"), PotionEffectType.SLOW_FALLING), 1, seconds[i]);
            assertEffect(
                    eat(create(size + "_cooked_bone_pike"), PotionEffectType.HEALTH_BOOST), levels[i], seconds[i]);
        }
    }

    private static void assertEffect(PotionEffect effect, int level, int seconds) {
        assertNotNull(effect);
        assertEquals(level - 1, effect.getAmplifier());
        assertEquals(seconds * 20, effect.getDuration());
    }

    @Test
    void rawAndVanillaFishGiveNothing() {
        assertNull(eat(create("giant_salmon"), PotionEffectType.SPEED));
        assertNull(eat(create("giant_magma_fish"), PotionEffectType.FIRE_RESISTANCE));
        assertNull(eat(new ItemStack(Material.COOKED_SALMON), PotionEffectType.SPEED));
        assertNull(eat(new ItemStack(Material.COOKED_COD), PotionEffectType.REGENERATION));
    }

    @Test
    void theTooltipSaysTheEffectTheLevelAndTheDuration() {
        assertEquals("Speed II (2:00)", lastLine("big_cooked_salmon"));
        assertEquals("Water Breathing (10:00)", lastLine("giant_cooked_tropical_fish"));
        assertEquals("Regeneration I (0:30)", lastLine("small_cooked_cod"));
    }

    private String lastLine(String id) {
        return PlainTextComponentSerializer.plainText()
                .serialize(create(id).getItemMeta().lore().getLast());
    }
}

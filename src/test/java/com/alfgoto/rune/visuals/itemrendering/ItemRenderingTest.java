package com.alfgoto.rune.visuals.itemrendering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.CapacityCost;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ItemRenderingTest {

    private ItemRegistry registry;
    private RuneRegistry runes;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        registry = new ItemRegistry(plugin);
        registry.register(new RuneItem("rare_thing", Rarity.RARE, Material.PAPER, "test_rune"));
        runes = new RuneRegistry(plugin, registry, new CapacityCost(RuneConfig.defaults()));
        runes.register(new Rune(
                new RuneItem("test_rune", Rarity.RARE, Material.PAPER, "test_rune"),
                Effect.named("test_rune")
                        .with(5, 5, 4),
                Set.of(Fit.PLAYER, Fit.PICKAXE)));
        registry.addRedrawer(new ItemRenderer(runes, registry::toolStats));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void nameHasRarityColourAndTranslationKey() {
        ItemStack stack = registry.create(registry.get("rare_thing"), 1);
        TranslatableComponent name = (TranslatableComponent) stack.getItemMeta().itemName();
        assertEquals("rune.item.rare_thing", name.key());
        assertEquals("Rare Thing", name.fallback());
        assertEquals(Rarity.RARE.color(), name.color());
    }

    @Test
    void loreShowsRarityAndStatsPlaceholder() {
        ItemStack stack = registry.create(registry.get("rare_thing"), 1);
        List<Component> lore = stack.getItemMeta().lore();
        assertEquals(2, lore.size());
        assertEquals("rune.rarity.rare", ((TranslatableComponent) lore.get(0).children().get(2)).key());
        assertEquals("rune.item.lore.stats_placeholder", ((TranslatableComponent) lore.get(1)).key());
    }

    @Test
    void runeLoreShowsRarityCostAndFitsWithNoRankLineBelowMax() {
        ItemStack stack = runes.create(runes.get("test_rune"), 2);
        List<Component> lore = stack.getItemMeta().lore();
        assertEquals(3, lore.size());
        assertEquals("rune.rarity.rare", ((TranslatableComponent) lore.get(0).children().get(2)).key());
        TranslatableComponent cost = (TranslatableComponent) lore.get(1);
        assertEquals("rune.item.lore.capacity_cost", cost.key());
        assertEquals(Component.text(4), cost.arguments().get(0).asComponent()); // Rare 3 + 1 per Rank above 1
        TranslatableComponent fits = (TranslatableComponent) lore.get(2);
        assertEquals("rune.item.lore.fits", fits.key());
    }

    @Test
    void runeLoreShowsMaxRankLineAtMaxRank() {
        ItemStack stack = runes.create(runes.get("test_rune"), 4);
        List<Component> lore = stack.getItemMeta().lore();
        assertEquals(4, lore.size());
        TranslatableComponent max = (TranslatableComponent) lore.get(1);
        assertEquals("rune.item.lore.max_rank", max.key());
        assertEquals(NamedTextColor.GOLD, max.color());
        assertEquals("rune.item.lore.capacity_cost", ((TranslatableComponent) lore.get(2)).key());
    }

    @Test
    void toolLoreShowsHarvestTierSlotsAndCapacity() {
        registry.register(RuneItem.tool("lore_pick", Rarity.RARE, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT));
        ItemStack stack = registry.create(registry.get("lore_pick"), 1);
        List<Component> lore = stack.getItemMeta().lore();
        assertEquals("rune.item.lore.harvest_tier", ((TranslatableComponent) lore.get(1)).key());
        TranslatableComponent slots = (TranslatableComponent) lore.get(2);
        assertEquals("rune.item.lore.slots", slots.key());
        assertEquals(Component.text(3).color(NamedTextColor.WHITE), slots.arguments().get(0).asComponent());
        TranslatableComponent capacity = (TranslatableComponent) lore.get(3);
        assertEquals("rune.item.lore.capacity", capacity.key());
        assertEquals(Component.text(10).color(NamedTextColor.WHITE), capacity.arguments().get(0).asComponent());
    }

    @Test
    void toolLoreShowsMasteryProgressAndTotalCapacity() {
        registry.register(RuneItem.tool("mastery_pick", Rarity.RARE, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT));
        ToolMastery mastery = new ToolMastery(
                MockBukkit.createMockPlugin(), registry, com.alfgoto.rune.foundations.config.ToolConfig.defaults());
        registry.addRedrawer(new ItemRenderer(runes, registry::toolStats, mastery::status));
        ItemStack stack = registry.create(registry.get("mastery_pick"), 1);
        mastery.add(stack, 620);
        List<Component> lore = stack.getItemMeta().lore();
        TranslatableComponent capacity = null;
        TranslatableComponent line = null;
        TranslatableComponent next = null;
        for (Component c : lore) {
            if (c instanceof TranslatableComponent t) {
                switch (t.key()) {
                    case "rune.item.lore.capacity" -> capacity = t;
                    case "rune.item.lore.mastery" -> line = t;
                    case "rune.item.lore.mastery_next" -> next = t;
                    default -> {}
                }
            }
        }
        // Rare Capacity 10 + 1 earned = 11; +75% of 10 rounds down to a max of +7; 120 / 500 to the next.
        assertEquals(Component.text(11).color(NamedTextColor.WHITE), capacity.arguments().get(0).asComponent());
        assertEquals(Component.text(1).color(NamedTextColor.WHITE), line.arguments().get(0).asComponent());
        assertEquals(Component.text(7).color(NamedTextColor.WHITE), line.arguments().get(1).asComponent());
        assertEquals(Component.text(120).color(NamedTextColor.WHITE), next.arguments().get(0).asComponent());
        assertEquals(Component.text(500).color(NamedTextColor.WHITE), next.arguments().get(1).asComponent());
    }

    @Test
    void maxedMasteryShowsTheMaxLine() {
        registry.register(RuneItem.tool("maxed_pick", Rarity.COMMON, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT));
        ToolMastery mastery = new ToolMastery(
                MockBukkit.createMockPlugin(), registry, com.alfgoto.rune.foundations.config.ToolConfig.defaults());
        registry.addRedrawer(new ItemRenderer(runes, registry::toolStats, mastery::status));
        ItemStack stack = registry.create(registry.get("maxed_pick"), 1);
        mastery.add(stack, 100_000);
        List<String> keys = stack.getItemMeta().lore().stream()
                .filter(c -> c instanceof TranslatableComponent) // the Rarity line starts with its icon
                .map(c -> ((TranslatableComponent) c).key())
                .toList();
        assertEquals(true, keys.contains("rune.item.lore.mastery_max"));
        assertEquals(false, keys.contains("rune.item.lore.mastery_next"));
    }

    @Test
    void changingDataRedrawsTheLore() {
        ItemStack stack = registry.create(registry.get("rare_thing"), 1);
        stack.editMeta(m -> m.lore(List.of(Component.text("old"))));
        registry.update(stack, m -> {});
        assertEquals(2, stack.getItemMeta().lore().size());
    }

    @Test
    void brokenToolShowsBrokenFirstAndItGoesWhenRepaired() {
        boolean[] broken = {false};
        registry.addRedrawer(new ItemRenderer(runes, registry::toolStats).withBrokenCheck((m, i) -> broken[0]));
        registry.register(RuneItem.tool("broken_pick", Rarity.RARE, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT));
        ItemStack stack = registry.create(registry.get("broken_pick"), 1);
        assertEquals(false, firstIsBroken(stack));
        broken[0] = true;
        registry.redraw(stack);
        assertEquals(true, firstIsBroken(stack));
        broken[0] = false;
        registry.redraw(stack);
        assertEquals(false, firstIsBroken(stack));
    }

    @Test
    void healthyOrNonGearItemsAreNeverBroken() {
        registry.register(RuneItem.tool("healthy_pick", Rarity.RARE, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT));
        ItemStack pick = registry.create(registry.get("healthy_pick"), 1);
        assertEquals(false, BrokenToolListener.isBroken(pick.getItemMeta(), registry.get("healthy_pick")));
        ItemStack thing = registry.create(registry.get("rare_thing"), 1);
        assertEquals(false, BrokenToolListener.isBroken(thing.getItemMeta(), registry.get("rare_thing")));
    }

    private static boolean firstIsBroken(ItemStack stack) {
        return stack.getItemMeta().lore().get(0) instanceof TranslatableComponent t
                && t.key().equals("rune.item.lore.broken");
    }

    @Test
    void vanillaStackIsLeftAlone() {
        ItemStack stack = new ItemStack(Material.PAPER);
        registry.update(stack, m -> {});
        registry.redraw(stack);
        assertNull(stack.getItemMeta().lore());
    }
}

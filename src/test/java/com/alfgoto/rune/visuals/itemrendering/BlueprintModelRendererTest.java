package com.alfgoto.rune.visuals.itemrendering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class BlueprintModelRendererTest {

    private Blueprints blueprints;
    private ItemRegistry items;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        blueprints = plugin.context().get(Blueprints.class);
        items = plugin.context().get(ItemRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void blueprintIdGoesIntoCustomModelData() {
        ItemStack stack = blueprints.create(blueprints.find("test_blueprint").orElseThrow());
        assertEquals(new NamespacedKey("rune", "blueprint"), stack.getItemMeta().getItemModel());
        assertEquals(List.of("test_blueprint"), stack.getData(DataComponentTypes.CUSTOM_MODEL_DATA).strings());
    }

    @Test
    void aBlueprintItemWithNoIdGetsNoCustomModelData() {
        ItemStack stack = items.create(items.get(Blueprints.ITEM_ID), 1);
        assertFalse(stack.hasData(DataComponentTypes.CUSTOM_MODEL_DATA));
    }
}

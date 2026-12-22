package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.ArmorLine;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.util.List;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The worn look: every piece of the 4 armor lines carries the equipment asset of its line and Rarity. */
class ArmorLineSkinTest {

    private ItemRegistry items;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        items = MockBukkit.load(RunePlugin.class).context().get(ItemRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack create(String line, Rarity rarity, ArmorKind kind) {
        return items.create(items.get(ArmorLine.pieceId(line, rarity, kind)), 1);
    }

    @Test
    void allEightyPiecesWearTheSkinOfTheirLineAndRarity() {
        for (String line : List.of(
                BulwarkModule.LINE, GaleLineModule.LINE, StormArmorLineModule.LINE, VerdantArmorModule.LINE)) {
            for (Rarity rarity : Rarity.values()) {
                String asset = line + "_" + rarity.id();
                for (ArmorKind kind : ArmorKind.values()) {
                    Equippable equippable = create(line, rarity, kind).getData(DataComponentTypes.EQUIPPABLE);
                    assertNotNull(equippable, asset + " " + kind.id());
                    assertEquals(kind.equipmentSlot(), equippable.slot());
                    assertEquals("rune:" + asset, equippable.assetId().asString());
                }
                assertNotNull(
                        getClass().getResource("/pack/assets/rune/equipment/" + asset + ".json"),
                        "Missing equipment file in the pack: " + asset);
            }
        }
    }

    @Test
    void aLineWithoutEquipmentKeepsTheVanillaLook() {
        ItemStack stack = create(TestArmorLineModule.LINE, Rarity.COMMON, ArmorKind.HELMET);
        assertFalse(stack.hasData(DataComponentTypes.EQUIPPABLE));
    }
}

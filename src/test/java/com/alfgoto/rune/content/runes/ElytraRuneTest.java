package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.List;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Elytra (docs/jobs/agility.md): the glider component follows the Rune and the Broken state. */
class ElytraRuneTest {

    private PlayerMock player;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private Rune elytra;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        elytra = plugin.context().get(RuneRegistry.class).get("elytra");
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack gear(String id) {
        return items.create(items.get(id), 1);
    }

    private ItemStack wings() {
        ItemStack chestplate = gear("gale_rare_chestplate");
        assertEquals(Result.INSTALLED, loadout.install(chestplate, elytra, 1));
        return chestplate;
    }

    private static boolean glides(ItemStack stack) {
        return stack.hasData(DataComponentTypes.GLIDER);
    }

    /** The mock server only knows a max durability that is set on the meta. */
    private static void damage(ItemStack stack, int damage) {
        stack.editMeta(Damageable.class, meta -> {
            meta.setMaxDamage(100);
            meta.setDamage(damage);
        });
    }

    @Test
    void legendaryWithNoRankForChestplatesOnly() {
        assertEquals(Rarity.LEGENDARY, elytra.item().rarity());
        assertFalse(elytra.allowsRank(2));
        assertEquals(Result.DOES_NOT_FIT, loadout.install(gear("gale_rare_boots"), elytra, 1));
        assertEquals(Result.OVER_CAPACITY, loadout.install(gear("gale_uncommon_chestplate"), elytra, 1));
    }

    @Test
    void theComponentComesAndGoesWithTheRune() {
        assertFalse(glides(gear("gale_rare_chestplate")));
        ItemStack chestplate = wings();
        assertTrue(glides(chestplate));
        // The armor stays.
        assertFalse(chestplate.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().isEmpty());

        loadout.uninstall(chestplate, 1);
        assertFalse(glides(chestplate));
    }

    @Test
    void itSurvivesARedraw() {
        ItemStack chestplate = wings();
        items.redraw(chestplate);
        assertTrue(glides(chestplate));
    }

    @Test
    void itSurvivesAnUpgrade() {
        ItemStack result = gear("gale_epic_chestplate");
        assertTrue(loadout.inherit(result, List.of(wings())).isEmpty());
        assertTrue(glides(result));
    }

    @Test
    void theLastHitTakesTheWingsAway() {
        ItemStack chestplate = wings();
        damage(chestplate, 99);
        PlayerItemDamageEvent event = new PlayerItemDamageEvent(player, chestplate, 1);
        MockBukkit.getMock().getPluginManager().callEvent(event);
        assertTrue(event.isCancelled()); // Broken, not destroyed
        assertFalse(glides(chestplate));
    }

    @Test
    void aBrokenChestplateCannotGlideUntilItIsRepaired() {
        ItemStack chestplate = wings();
        damage(chestplate, 100);
        items.redraw(chestplate);
        assertFalse(glides(chestplate));

        // What an anvil repair does: less damage, then a redraw.
        damage(chestplate, 40);
        items.redraw(chestplate);
        assertTrue(glides(chestplate));
    }
}

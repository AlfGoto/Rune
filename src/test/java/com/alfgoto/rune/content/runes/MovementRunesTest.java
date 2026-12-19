package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Soul Speed, Depth Strider and Swift Sneak (D18): where they fit, and that their layers compose. */
class MovementRunesTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune(String id) {
        return plugin.context().get(RuneRegistry.class).get(id);
    }

    @Test
    void eachRuneFitsOnlyItsPiece() {
        assertEquals(Set.of(Fit.BOOTS), rune("soul_speed").fits());
        assertEquals(Set.of(Fit.BOOTS), rune("depth_strider").fits());
        assertEquals(Set.of(Fit.LEGGINGS), rune("swift_sneak").fits());
    }

    @Test
    void raritiesFollowD18() {
        assertEquals(Rarity.UNCOMMON, rune("soul_speed").rarity());
        assertEquals(Rarity.RARE, rune("depth_strider").rarity());
        assertEquals(Rarity.RARE, rune("swift_sneak").rarity());
    }

    @Test
    void onlySoulSandAndSoilCount() {
        assertTrue(MovementRunes.isSoulBlock(Material.SOUL_SAND));
        assertTrue(MovementRunes.isSoulBlock(Material.SOUL_SOIL));
        assertFalse(MovementRunes.isSoulBlock(Material.SAND));
    }

    @Test
    void layersComposeWithOtherLayersAndClearOneByOne() {
        AttributeLayers layers = new AttributeLayers(plugin);
        for (var pair : new Attribute[][] {
            {Attribute.MOVEMENT_EFFICIENCY},
            {Attribute.WATER_MOVEMENT_EFFICIENCY},
            {Attribute.SNEAKING_SPEED}
        }) {
            Attribute attribute = pair[0];
            var instance = player.getAttribute(attribute);
            double base = instance.getValue();
            layers.set(player, attribute, MovementRunes.SOUL_SPEED, 0.2, Operation.ADD_NUMBER);
            layers.set(player, attribute, "other_effect", 0.1, Operation.ADD_NUMBER);
            assertEquals(base + 0.3, instance.getValue(), 1e-9);
            layers.clear(player, attribute, "other_effect");
            assertEquals(base + 0.2, instance.getValue(), 1e-9);
            layers.clear(player, attribute, MovementRunes.SOUL_SPEED);
        }
    }
}

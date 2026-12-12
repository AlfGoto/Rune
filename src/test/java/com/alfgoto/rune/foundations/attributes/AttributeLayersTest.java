package com.alfgoto.rune.foundations.attributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** MockBukkit has no SCALE attribute, so MOVEMENT_SPEED stands in: same MULTIPLY_SCALAR_1 composition. */
class AttributeLayersTest {

    private static final Attribute ATTRIBUTE = Attribute.MOVEMENT_SPEED;

    private AttributeLayers layers;
    private Player player;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        layers = new AttributeLayers(MockBukkit.createMockPlugin());
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private double value() {
        return player.getAttribute(ATTRIBUTE).getValue();
    }

    @Test
    void threeScaleLayersMultiplyAndClearingOneKeepsTheOthers() {
        double base = value();
        layers.set(player, ATTRIBUTE, "growth", 0.5, Operation.MULTIPLY_SCALAR_1);
        layers.set(player, ATTRIBUTE, "shrink", -0.2, Operation.MULTIPLY_SCALAR_1);
        layers.set(player, ATTRIBUTE, "worm_form", 1.0, Operation.MULTIPLY_SCALAR_1);
        assertEquals(base * 1.5 * 0.8 * 2.0, value(), 1e-9);

        layers.clear(player, ATTRIBUTE, "shrink");
        assertEquals(base * 1.5 * 2.0, value(), 1e-9);
        assertTrue(layers.has(player, ATTRIBUTE, "growth"));
        assertFalse(layers.has(player, ATTRIBUTE, "shrink"));
        assertTrue(layers.has(player, ATTRIBUTE, "worm_form"));
    }

    @Test
    void settingAgainUpdatesTheSameLayer() {
        double base = value();
        layers.set(player, ATTRIBUTE, "growth", 0.5, Operation.MULTIPLY_SCALAR_1);
        layers.set(player, ATTRIBUTE, "growth", 0.25, Operation.MULTIPLY_SCALAR_1);
        assertEquals(base * 1.25, value(), 1e-9);
        assertEquals(1, player.getAttribute(ATTRIBUTE).getModifiers().size());
    }

    @Test
    void zeroClearsTheLayer() {
        layers.set(player, ATTRIBUTE, "growth", 0.5, Operation.MULTIPLY_SCALAR_1);
        layers.set(player, ATTRIBUTE, "growth", 0, Operation.MULTIPLY_SCALAR_1);
        assertFalse(layers.has(player, ATTRIBUTE, "growth"));
    }

    @Test
    void sameEffectOnTwoAttributesIsTwoLayers() {
        layers.set(player, ATTRIBUTE, "worm", 1.0, Operation.MULTIPLY_SCALAR_1);
        layers.set(player, Attribute.MAX_HEALTH, "worm", 1.0, Operation.MULTIPLY_SCALAR_1);
        layers.clear(player, ATTRIBUTE, "worm");
        assertFalse(layers.has(player, ATTRIBUTE, "worm"));
        assertTrue(layers.has(player, Attribute.MAX_HEALTH, "worm"));
    }
}

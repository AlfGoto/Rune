package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.crafting.ArmorLine;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Auto-step: step height per Rank, off while sneaking, the highest step counts. */
class AutoStepTest {

    private static final double VANILLA = 0.6;

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private AttributeInstance stepHeight;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        player = server.addPlayer();
        stepHeight = player.getAttribute(Attribute.STEP_HEIGHT);
        stepHeight.setBaseValue(VANILLA);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune() {
        return plugin.context().get(RuneRegistry.class).get(AutoStep.ID);
    }

    private void wear(int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack leggings =
                items.create(items.get(ArmorLine.pieceId("gale", Rarity.RARE, ArmorKind.LEGGINGS)), 1);
        plugin.context().get(ToolLoadout.class).install(leggings, rune(), rank);
        player.getInventory().setLeggings(leggings);
    }

    private void beat() {
        server.getScheduler().performTicks(2);
    }

    @Test
    void uncommonLeggingsRuneWithThreeRanks() {
        assertEquals(Set.of(Fit.LEGGINGS), rune().fits());
        assertEquals(Rarity.UNCOMMON, rune().rarity());
        assertEquals(3, rune().maxRank().orElseThrow());
    }

    @Test
    void stepHeightFollowsTheRank() {
        double[] heights = {1, 1.5, 2};
        for (int rank = 1; rank <= heights.length; rank++) {
            wear(rank);
            beat();
            assertEquals(heights[rank - 1], stepHeight.getValue(), 1e-9);
        }
    }

    @Test
    void takingTheLeggingsOffClearsIt() {
        wear(3);
        beat();
        player.getInventory().setLeggings(null);
        beat();
        assertEquals(VANILLA, stepHeight.getValue(), 1e-9);
    }

    @Test
    void sneakingTurnsItOffAtOnce() {
        wear(1);
        beat();
        server.getPluginManager().callEvent(new PlayerToggleSneakEvent(player, true));
        assertEquals(VANILLA, stepHeight.getValue(), 1e-9);
        player.setSneaking(true);
        beat();
        assertEquals(VANILLA, stepHeight.getValue(), 1e-9);
        player.setSneaking(false);
        beat();
        assertEquals(1, stepHeight.getValue(), 1e-9);
    }

    @Test
    void theHighestStepCountsWithWormForm() {
        AttributeLayers layers = new AttributeLayers(plugin);
        double worm = plugin.context().config().runeNumber("worm_form", "step-height-bonus").getAsDouble();
        wear(3);
        beat();
        // Worm Form starts while Auto-step is on: 2 wins over 1.
        layers.set(player, Attribute.STEP_HEIGHT, WormFormModule.ID, worm, Operation.ADD_NUMBER);
        beat();
        assertEquals(2, stepHeight.getValue(), 1e-9);
        // Rank 1 is as high as Worm Form (1): they don't add up.
        wear(1);
        beat();
        assertEquals(VANILLA + worm, stepHeight.getValue(), 1e-9);
        // Worm Form ends: Auto-step is back on its own.
        layers.clear(player, Attribute.STEP_HEIGHT, WormFormModule.ID);
        beat();
        assertEquals(1, stepHeight.getValue(), 1e-9);
    }

    @Test
    void onlyAHighStepGetsTheFeedback() {
        Location ground = new Location(server.addSimpleWorld("steps"), 0, 64, 0);
        assertTrue(AutoStep.isStep(ground, ground.clone().add(0.3, 1, 0), 1));
        // A vanilla step, a climb higher than the Rune, a teleport.
        assertFalse(AutoStep.isStep(ground, ground.clone().add(0.3, 0.5, 0), 1));
        assertFalse(AutoStep.isStep(ground, ground.clone().add(0.3, 2, 0), 1));
        assertFalse(AutoStep.isStep(ground, ground.clone().add(20, 1, 0), 1));
    }
}

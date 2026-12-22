package com.alfgoto.rune.content.quests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.MovementMode;
import com.alfgoto.rune.gameplay.quests.QuestBook;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class AgilityQuestsModuleTest {

    private static final Map<String, MovementMode> MODES = Map.of(
            "agility_run", MovementMode.WALK,
            "agility_swim", MovementMode.SWIM,
            "agility_boat", MovementMode.BOAT,
            "agility_climb", MovementMode.CLIMB,
            "agility_glide", MovementMode.GLIDE);

    private RunePlugin plugin;
    private ServerMock server;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private QuestType type(String id) {
        return plugin.context().get(QuestTypeRegistry.class).registry().get(id);
    }

    private JobActionEvent moved(MovementMode mode, double blocks, boolean fullXp) {
        return JobActionEvent.movement(
                player, AgilityJobModule.AGILITY, 1, player.getLocation(), mode, blocks, fullXp);
    }

    private void move(MovementMode mode, double blocks, boolean fullXp) {
        server.getPluginManager().callEvent(moved(mode, blocks, fullXp));
    }

    @Test
    void baseSizes() {
        Map<String, Integer> sizes = Map.of(
                "agility_run", 1000,
                "agility_swim", 200,
                "agility_boat", 800,
                "agility_climb", 100,
                "agility_glide", 1500);
        sizes.forEach((id, size) -> {
            assertEquals(size, type(id).baseSize(), id);
            assertEquals(AgilityJobModule.AGILITY, type(id).job(), id);
        });
    }

    @Test
    void eachTypeCountsItsOwnModeOnly() {
        MODES.forEach((id, own) -> {
            for (MovementMode mode : MovementMode.values()) {
                assertEquals(mode == own, type(id).objective().counts(moved(mode, 10, true)), id + " " + mode);
            }
        });
    }

    @Test
    void reducedDistanceDoesNotCount() {
        MODES.forEach((id, mode) -> assertFalse(type(id).objective().counts(moved(mode, 10, false)), id));
    }

    @Test
    void anActionThatIsNotMovementDoesNotCount() {
        JobActionEvent other = new JobActionEvent(player, AgilityJobModule.AGILITY);
        MODES.keySet().forEach(id -> assertFalse(type(id).objective().counts(other), id));
    }

    @Test
    void progressGrowsByTheBlocksMoved() {
        QuestBook book = plugin.context().get(QuestBook.class);
        book.set(player.getUniqueId(), 1, type("agility_run"), Rarity.COMMON);
        move(MovementMode.WALK, 10, true);
        move(MovementMode.WALK, 20, true);
        move(MovementMode.BOAT, 10, true);
        move(MovementMode.WALK, 10, false);
        assertEquals(30, book.progress(player.getUniqueId(), 1));
    }

    @Test
    void theQuestCompletesAtItsDistance() {
        QuestBook book = plugin.context().get(QuestBook.class);
        book.set(player.getUniqueId(), 1, type("agility_climb"), Rarity.COMMON);
        move(MovementMode.CLIMB, 90, true);
        assertEquals(90, book.progress(player.getUniqueId(), 1));
        move(MovementMode.CLIMB, 20, true);
        assertTrue(book.progress(player.getUniqueId(), 1) < 90, "a new Quest starts over");
    }

    @Test
    void glideIsNeverDrawnWithoutWings() {
        player.getInventory().setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
        assertFalse(type("agility_glide").canBeDrawnFor(player));
        assertFalse(type("agility_glide").canBeDrawnFor(null));
        List<String> drawn = drawnTypes();
        assertFalse(drawn.contains("agility_glide"));
        assertTrue(drawn.contains("agility_run"), "the other Agility Quests are still drawn");
    }

    @Test
    void glideIsDrawnWithAnElytra() {
        player.getInventory().setChestplate(new ItemStack(Material.ELYTRA));
        assertTrue(drawnTypes().contains("agility_glide"));
    }

    @Test
    void aChestplateWithTheGliderComponentIsWings() {
        ItemStack chestplate = new ItemStack(Material.IRON_CHESTPLATE);
        chestplate.setData(DataComponentTypes.GLIDER);
        player.getInventory().setChestplate(chestplate);
        assertTrue(type("agility_glide").canBeDrawnFor(player));
    }

    /** The Quest Types of many redraws. */
    private List<String> drawnTypes() {
        QuestBook book = plugin.context().get(QuestBook.class);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            for (int slot = 1; slot <= QuestBook.SLOTS; slot++) {
                book.replace(player.getUniqueId(), slot).ifPresent(quest -> out.add(quest.type().id()));
            }
        }
        return out;
    }
}

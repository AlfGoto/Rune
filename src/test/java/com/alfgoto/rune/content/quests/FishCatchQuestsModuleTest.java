package com.alfgoto.rune.content.quests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.Catch;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.quests.QuestBook;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.Material;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FishCatchQuestsModuleTest {

    private RunePlugin plugin;
    private ServerMock server;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private QuestType type(String id) {
        return plugin.context().get(QuestTypeRegistry.class).registry().get(id);
    }

    private QuestBook book() {
        return plugin.context().get(QuestBook.class);
    }

    private ItemStack item(String id) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        return items.create(items.get(id), 1);
    }

    private ItemStack rune() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        return runes.create(runes.obtainable().iterator().next(), 1);
    }

    private void fish(ItemStack stack, Rarity rarity) {
        Catch caught = new Catch(stack, rarity, false, "ocean");
        server.getPluginManager()
                .callEvent(JobActionEvent.caught(
                        player, FishingJobModule.FISHING, 1, player.getLocation(), null, caught));
    }

    /** Puts the Quest in slot 1 and catches a cod, a Big cod, a Nether fish, a Rune and a stick. */
    private int progressOfOneCatchEach(String id) {
        book().set(player.getUniqueId(), 1, type(id), Rarity.COMMON);
        fish(item("small_cod"), Rarity.COMMON);
        fish(item("big_cod"), Rarity.RARE);
        fish(item("small_magma_fish"), Rarity.COMMON);
        fish(rune(), Rarity.EPIC);
        fish(new ItemStack(Material.STICK), Rarity.COMMON);
        return book().progress(player.getUniqueId(), 1);
    }

    @Test
    void baseSizes() {
        String[] ids = {"fish_catch", "fish_size", "fish_variety", "fish_treasure"};
        int[] sizes = {10, 2, 4, 2};
        for (int i = 0; i < ids.length; i++) {
            assertEquals(sizes[i], type(ids[i]).baseSize(), ids[i]);
            assertEquals(FishingJobModule.FISHING, type(ids[i]).job(), ids[i]);
        }
    }

    @Test
    void catchCountsEveryFishAndNothingElse() {
        assertEquals(3, progressOfOneCatchEach("fish_catch"));
    }

    @Test
    void sizeCountsRareOrBiggerFishOnly() {
        assertEquals(1, progressOfOneCatchEach("fish_size"));
    }

    @Test
    void varietyCountsEachKindOnceWhateverItsSize() {
        assertEquals(2, progressOfOneCatchEach("fish_variety"));
    }

    @Test
    void treasureCountsRunesOnly() {
        assertEquals(1, progressOfOneCatchEach("fish_treasure"));
    }

    @Test
    void varietyIsCappedAtTheKindsThatExist() {
        // Cod, salmon, pufferfish, tropical fish and the 3 Nether fish.
        assertEquals(7, type("fish_variety").maxSize());
        assertEquals(4, book().target(type("fish_variety"), Rarity.COMMON));
        assertEquals(7, book().target(type("fish_variety"), Rarity.LEGENDARY));
    }

    @Test
    void anActionThatIsNotACatchDoesNotCount() {
        JobActionEvent other = new JobActionEvent(player, FishingJobModule.FISHING);
        for (String id : new String[] {"fish_catch", "fish_size", "fish_variety", "fish_treasure"}) {
            book().set(player.getUniqueId(), 1, type(id), Rarity.COMMON);
            server.getPluginManager().callEvent(other);
            assertEquals(0, book().progress(player.getUniqueId(), 1), id);
        }
    }
}

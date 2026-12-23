package com.alfgoto.rune.content.quests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.Catch;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.quests.Quest;
import com.alfgoto.rune.gameplay.quests.QuestBook;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class FishPlaceQuestModuleTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private QuestBook book;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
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
        book = plugin.context().get(QuestBook.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private QuestType type() {
        return plugin.context().get(QuestTypeRegistry.class).registry().get("fish_place");
    }

    private void catchIn(SpotFamily family, boolean junk) {
        Catch caught = new Catch(new ItemStack(Material.COD), Rarity.COMMON, junk, family.id());
        server.getPluginManager()
                .callEvent(JobActionEvent.caught(
                        player, FishingJobModule.FISHING, 1, player.getLocation(), null, caught));
    }

    /** Redraws slot 1 until it asks for {@code family}. */
    private Quest questFor(SpotFamily family) {
        for (int i = 0; i < 200; i++) {
            Quest quest = book.set(player.getUniqueId(), 1, type(), Rarity.COMMON);
            if (quest.variant().equals(family.id())) {
                return quest;
            }
        }
        throw new AssertionError("never drawn: " + family);
    }

    private ItemStack plainRod() {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        return items.create(items.get("test_fishing_rod"), 1);
    }

    private ItemStack lavaRod() {
        ItemStack rod = plainRod();
        ToolLoadout loadout = plugin.context().get(ToolLoadout.class);
        var rune = plugin.context().get(RuneRegistry.class).find("lava_fishing").orElseThrow();
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(rod, rune, 1));
        return rod;
    }

    /** The families of many draws. */
    private Set<String> drawnFamilies() {
        Set<String> out = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            book.replace(player.getUniqueId(), 1)
                    .filter(quest -> quest.type().id().equals("fish_place"))
                    .ifPresent(quest -> out.add(quest.variant()));
        }
        return out;
    }

    @Test
    void tenCatchesAtCommon() {
        assertEquals(FishingJobModule.FISHING, type().job());
        assertEquals(10, type().baseSize());
    }

    @Test
    void onlyCatchesOfTheRightFamilyCount() {
        for (SpotFamily asked : SpotFamily.values()) {
            player.getInventory().setItem(20, lavaRod());
            questFor(asked);
            for (SpotFamily other : SpotFamily.values()) {
                if (other != asked) {
                    catchIn(other, false);
                }
            }
            assertEquals(0, book.progress(player.getUniqueId(), 1), asked.id());
            catchIn(asked, false);
            catchIn(asked, true);
            assertEquals(2, book.progress(player.getUniqueId(), 1), "junk is a catch too: " + asked.id());
        }
    }

    @Test
    void anActionThatIsNotACatchDoesNotCount() {
        questFor(SpotFamily.OCEAN);
        server.getPluginManager().callEvent(new JobActionEvent(player, FishingJobModule.FISHING));
        assertEquals(0, book.progress(player.getUniqueId(), 1));
    }

    @Test
    void theFamilyStaysWithTheQuest() {
        String family = questFor(SpotFamily.CAVE).variant();
        for (int i = 0; i < 20; i++) {
            assertEquals(family, book.slots(player.getUniqueId()).get(1).variant());
        }
    }

    @Test
    void noNetherWithoutAWayToFishInLava() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.FISHING_ROD));
        player.getInventory().setItem(20, plainRod());
        assertEquals(Set.of("ocean", "cave"), drawnFamilies());
        assertFalse(type().variantsFor(null).contains("nether"));
    }

    @Test
    void aLavaRodAnywhereInTheInventoryAllowsTheNether() {
        player.getInventory().setItem(20, lavaRod());
        assertEquals(Set.of("ocean", "cave", "nether"), drawnFamilies());
    }

    @Test
    void aBrokenLavaRodDoesNotAllowTheNether() {
        player.getInventory().setItem(20, lavaRod());
        assertTrue(type().variantsFor(player).contains("nether"));
        // MockBukkit keeps no max damage from the item's data component: set both.
        player.getInventory().getItem(20).editMeta(Damageable.class, meta -> {
            meta.setMaxDamage(6);
            meta.setDamage(6);
        });
        assertFalse(type().variantsFor(player).contains("nether"));
    }

    @Test
    void theQuestNameSaysWhereToFish() {
        Quest quest = questFor(SpotFamily.CAVE);
        assertEquals("rune.quest.fish_place.cave", quest.translationKey());
        assertTrue(quest.nameArgs().isEmpty());
    }
}

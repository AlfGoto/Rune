package com.alfgoto.rune.gameplay.quests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.caches.CoreCachesModule;
import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.caches.Caches;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class QuestTrackerTest {

    private PlayerMock player;
    private JobProgress progress;
    private QuestBook book;
    private QuestTracker tracker;
    private Caches caches;
    private final QuestType mineTest = new QuestType("minetest", CoreJobs.MINING, 3);

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        player = server.addPlayer();
        PdcPlayerStorage storage = new PdcPlayerStorage(plugin);
        progress = new JobProgress(storage, new LevelCurve(50, 1.3), new LevelCurve(200, 1.3));
        QuestTypeRegistry types = new QuestTypeRegistry();
        types.register(mineTest);
        RuneConfig config = RuneConfig.defaults();
        book = new QuestBook(storage, progress, types.registry(), config, new Random(1), () -> 0);
        ItemRegistry items = new ItemRegistry(plugin);
        CoreCachesModule.items().forEach(items::register);
        caches = new Caches(plugin, items, null, null, new Random(3));
        tracker = new QuestTracker(book, progress, config, caches, new Random(2));
        book.set(player.getUniqueId(), 1, mineTest, Rarity.COMMON);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void jobActionsOfTheQuestJobAddProgress() {
        tracker.onJobAction(new JobActionEvent(player, CoreJobs.MINING));
        assertEquals(1, book.progress(player.getUniqueId(), 1));
        tracker.onJobAction(new JobActionEvent(player, CoreJobs.WOODCUTTING));
        assertEquals(1, book.progress(player.getUniqueId(), 1), "another Job does not count");
    }

    @Test
    void varietyCountsEachKeyOnceAndTreeActionsOnlyCountForTheirType() {
        QuestType variety = new QuestType("variety", CoreJobs.WOODCUTTING, 5, e -> true)
                .distinctBy(e -> e.xp() > 0 ? "a" : "b");
        QuestType grown = new QuestType("grown", CoreJobs.WOODCUTTING, 5).counting(QuestAction.TREE_GROWN);
        book.set(player.getUniqueId(), 1, variety, Rarity.COMMON);
        book.set(player.getUniqueId(), 2, grown, Rarity.COMMON);
        tracker.onJobAction(new JobActionEvent(player, CoreJobs.WOODCUTTING, 1, null, null));
        tracker.onJobAction(new JobActionEvent(player, CoreJobs.WOODCUTTING, 1, null, null));
        assertEquals(1, book.progress(player.getUniqueId(), 1), "same key counts once");
        tracker.onJobAction(new JobActionEvent(player, CoreJobs.WOODCUTTING, 0, null, null));
        assertEquals(2, book.progress(player.getUniqueId(), 1));
        assertEquals(0, book.progress(player.getUniqueId(), 2), "block actions do not count as grown trees");
        tracker.onQuestAction(new QuestActionEvent(player, CoreJobs.WOODCUTTING, QuestAction.TREE_GROWN, null, null));
        assertEquals(1, book.progress(player.getUniqueId(), 2));
        assertEquals(2, book.progress(player.getUniqueId(), 1), "a grown tree is not a block");
    }

    @Test
    void targetIsCappedByMaxSize() {
        QuestType capped = new QuestType("capped", CoreJobs.WOODCUTTING, 5).cappedAt(12);
        assertEquals(12, book.target(capped, Rarity.LEGENDARY));
        assertEquals(5, book.target(capped, Rarity.COMMON));
    }

    @Test
    void completionRewardsAndDrawsANewQuest() {
        double jobXpBefore = progress.jobXp(player.getUniqueId(), CoreJobs.MINING);
        double accountBefore = progress.accountXp(player.getUniqueId());
        for (int i = 0; i < mineTest.baseSize(); i++) {
            tracker.onJobAction(new JobActionEvent(player, CoreJobs.MINING));
        }
        assertEquals(0, book.progress(player.getUniqueId(), 1), "the new Quest starts at 0");
        assertEquals(3, book.active(player.getUniqueId()).size());
        assertTrue(progress.jobXp(player.getUniqueId(), CoreJobs.MINING) >= jobXpBefore + 50);
        assertEquals(accountBefore + 25, progress.accountXp(player.getUniqueId()), 1e-6, "bonus only, no loot roll");
        long given = Arrays.stream(player.getInventory().getContents())
                .filter(stack -> caches.rarityOf(stack).filter(r -> r == Rarity.COMMON).isPresent())
                .count();
        assertEquals(1, given, "one Cache of the Quest Tier");
    }
}

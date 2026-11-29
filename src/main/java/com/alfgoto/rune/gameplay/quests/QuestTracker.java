package com.alfgoto.rune.gameplay.quests;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.Numbers;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.LootRoller;
import com.alfgoto.rune.gameplay.rewards.LootTable;
import com.alfgoto.rune.gameplay.rewards.LootTableRegistry;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.gameplay.structureloot.StructureLoot;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Counts Quest progress and completes Quests. Each {@link JobActionEvent} adds 1 to every active Quest of
 * that Job (a Quest Type's {@link QuestObjective} can ignore some, e.g. wrong block or wrong tool). A
 * finished Quest gives Job XP and an Account XP bonus (config {@code quests.reward-*}) and the Drops of a
 * roll of the {@value #LOOT_TABLE} loot table at the Quest Tier, leaning to the Quest's Job.
 * Then the slot gets a new Quest.
 */
public final class QuestTracker implements Listener {

    /** The loot table a completed Quest rolls. Drops are given directly (no sealed Rune Cache yet). */
    public static final String LOOT_TABLE = "cache";

    private static final Key COMPLETE_SOUND = Key.key("minecraft", "ui.toast.challenge_complete");

    private final QuestBook book;
    private final JobProgress jobProgress;
    private final RuneConfig config;
    private final LootTableRegistry tables;
    private final LootRoller roller;
    private final RandomGenerator random;
    private final StructureLoot relics;

    public QuestTracker(
            QuestBook book,
            JobProgress jobProgress,
            RuneConfig config,
            LootTableRegistry tables,
            LootRoller roller,
            RandomGenerator random) {
        this(book, jobProgress, config, tables, roller, random, null);
    }

    /** With {@code relics}: a Legendary Quest also rolls the Relics of its Job (see {@link #relicTable}). */
    public QuestTracker(
            QuestBook book,
            JobProgress jobProgress,
            RuneConfig config,
            LootTableRegistry tables,
            LootRoller roller,
            RandomGenerator random,
            StructureLoot relics) {
        this.relics = relics;
        this.book = book;
        this.jobProgress = jobProgress;
        this.config = config;
        this.tables = tables;
        this.roller = roller;
        this.random = random;
    }

    @EventHandler
    public void onJobAction(JobActionEvent event) {
        count(event, QuestAction.BLOCK);
    }

    /** A felled or grown tree: counts for the Quest Types of that {@link QuestAction}. */
    @EventHandler
    public void onQuestAction(QuestActionEvent event) {
        count(new JobActionEvent(event.player(), event.job(), 0, event.block(), event.tool()), event.action());
    }

    private void count(JobActionEvent event, QuestAction action) {
        Player player = event.player();
        UUID id = player.getUniqueId();
        for (var entry : book.slots(id).entrySet()) {
            int slot = entry.getKey();
            Quest quest = entry.getValue();
            QuestType type = quest.type();
            if (!type.job().equals(event.job()) || type.action() != action || !type.objective().counts(event)) {
                continue;
            }
            if (type.distinct() != null) {
                String key = type.distinct().apply(event);
                if (key == null || !book.markSeen(id, slot, key)) {
                    continue;
                }
            }
            int done = book.advance(id, slot);
            if (done >= quest.target()) {
                complete(player, slot, quest);
            } else {
                Bukkit.getPluginManager().callEvent(new QuestProgressEvent(player, quest, done));
            }
        }
    }

    /** Rewards the finished Quest of {@code slot} and draws a new one. */
    void complete(Player player, int slot, Quest quest) {
        Job job = quest.type().job();
        int tier = quest.tier().ordinal();
        double jobXp = config.questRewardJobXp().get(tier);
        double accountXp = config.questRewardAccountXp().get(tier);
        // Replace first, so the slot is never left finished if a reward fails.
        Optional<Quest> next = book.replace(player.getUniqueId(), slot);
        jobProgress.addJobXp(player.getUniqueId(), job, jobXp);
        jobProgress.addAccountXpBonus(player.getUniqueId(), accountXp);
        List<Drop> drops = rollDrops(player, quest);
        for (Drop drop : drops) {
            drop.give(player);
        }
        player.sendMessage(Component.translatable(
                        "rune.quest.complete",
                        "Quest complete: %s - %s (%s)",
                        Component.translatable(job.translationKey(), job.fallbackName()),
                        Component.translatable(quest.type().translationKey(), quest.type().fallbackName()),
                        Text.rarityName(quest.tier()))
                .color(NamedTextColor.GOLD));
        player.sendMessage(Component.translatable(
                        "rune.quest.reward",
                        "Rewards: +%s %s XP, +%s Account XP",
                        Component.text(Numbers.format(jobXp)),
                        Component.translatable(job.translationKey(), job.fallbackName()),
                        Component.text(Numbers.format(accountXp)))
                .color(NamedTextColor.GREEN));
        for (Drop drop : drops) {
            player.sendMessage(Component.text("- ", NamedTextColor.GRAY).append(drop.describe()));
        }
        next.ifPresent(q -> player.sendMessage(QuestSubcommand.describe(
                "rune.quest.new", "New Quest %s: %s - %s (%s): %s", slot, q)));
        player.playSound(Sound.sound(COMPLETE_SOUND, Sound.Source.PLAYER, 1f, 1f));
    }

    private List<Drop> rollDrops(Player player, Quest quest) {
        List<Drop> drops = new ArrayList<>();
        Optional<LootTable> table = tables.registry().find(LOOT_TABLE);
        if (table.isPresent()) {
            RollContext context = RollContext.quest(player.getUniqueId(), quest.tier(), quest.type().job().id());
            drops.addAll(roller.roll(table.get(), context, random));
        }
        drops.addAll(rollRelics(player, quest));
        return drops;
    }

    /** The structure loot table that holds the Relics a Legendary Quest of {@code jobId} can reward. */
    public static String relicTable(String jobId) {
        return "rune:quests/" + jobId;
    }

    /**
     * Relics are ultra-rare rewards of Legendary Quests only. The odds and the Job Level gate (25) are the entries
     * of {@link #relicTable} in the {@code structure-loot} config, so a player under the gate gets nothing.
     */
    private List<Drop> rollRelics(Player player, Quest quest) {
        if (relics == null || quest.tier() != Rarity.LEGENDARY) {
            return List.of();
        }
        List<Drop> out = new ArrayList<>();
        for (StructureLoot.Result result :
                relics.roll(player.getUniqueId(), relicTable(quest.type().job().id()), random)) {
            out.add(new Drop() {
                @Override
                public Component describe() {
                    return result.name();
                }

                @Override
                public Rarity rarity() {
                    return Rarity.LEGENDARY;
                }

                @Override
                public ItemStack icon() {
                    return result.stack();
                }

                @Override
                public void give(Player to) {
                    GiveSubcommand.give(to, result.stack());
                }
            });
        }
        return out;
    }
}

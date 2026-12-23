package com.alfgoto.rune.gameplay.quests;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.registry.Registry;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.random.RandomGenerator;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * The 3 active Quests of each player, stored in {@link PlayerStorage} as {@code <type id>:<tier id>}
 * under {@code quest/slot/1..3}, with their progress under {@code quest/progress/1..3} and, for Types with
 * variants, the variant of the Quest under {@code quest/variant/1..3}. An empty slot is filled when the Quests are read, so a player always
 * has 3 as long as at least one Quest Type is eligible.
 */
public final class QuestBook {

    /** Number of active Quests. */
    public static final int SLOTS = 3;

    private final PlayerStorage storage;
    private final JobProgress progress;
    private final Registry<QuestType> types;
    private final RuneConfig config;
    private final TierDraw tierDraw;
    private final RandomGenerator random;
    private final RerollTokens rerollTokens;

    public QuestBook(
            PlayerStorage storage,
            JobProgress progress,
            Registry<QuestType> types,
            RuneConfig config,
            RandomGenerator random,
            LongSupplier worldDay) {
        this.rerollTokens = new RerollTokens(storage, config, worldDay);
        this.storage = storage;
        this.progress = progress;
        this.types = types;
        this.config = config;
        this.tierDraw = new TierDraw(config);
        this.random = random;
    }

    /** The active Quests, slot 1 first. Fills empty slots with a new Quest first. */
    public List<Quest> active(UUID player) {
        return new ArrayList<>(slots(player).values());
    }

    /** The active Quests by slot number (1..3), slot 1 first. A slot with no Quest is missing. */
    public Map<Integer, Quest> slots(UUID player) {
        Map<Integer, Quest> out = new LinkedHashMap<>();
        for (int slot = 1; slot <= SLOTS; slot++) {
            Quest quest = read(player, slot);
            if (quest == null) {
                quest = draw(player);
                if (quest == null) {
                    continue; // nothing eligible yet
                }
                write(player, slot, quest);
            }
            out.put(slot, quest);
        }
        return out;
    }

    /** Replaces the Quest in {@code slot} (1..3), ignoring Job Level and Tier gates. */
    public Quest set(UUID player, int slot, QuestType type, Rarity tier) {
        requireSlot(slot);
        Quest quest = quest(type, tier, pickVariant(type, Bukkit.getPlayer(player)));
        write(player, slot, quest);
        return quest;
    }

    /** Progress of the Quest in {@code slot} (1..3): how much of its objective is done. */
    public int progress(UUID player, int slot) {
        requireSlot(slot);
        try {
            return Math.max(0, Integer.parseInt(storage.get(player, progressKey(slot)).orElse("0")));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Adds 1 to the progress of the Quest in {@code slot} (1..3) and returns the new progress. */
    public int advance(UUID player, int slot) {
        return advance(player, slot, 1);
    }

    /** Adds {@code amount} to the progress of the Quest in {@code slot} (1..3) and returns the new progress. */
    public int advance(UUID player, int slot, int amount) {
        int now = progress(player, slot) + amount;
        storage.set(player, progressKey(slot), Integer.toString(now));
        return now;
    }

    /**
     * Remembers {@code key} for the Quest in {@code slot} (1..3), for Quest Types that count each key once
     * (Variety). Returns false when the key was already seen. Forgotten when the slot gets a new Quest.
     */
    public boolean markSeen(UUID player, int slot, String key) {
        requireSlot(slot);
        String raw = storage.get(player, seenKey(slot)).orElse("");
        List<String> seen = raw.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(raw.split(",")));
        if (seen.contains(key)) {
            return false;
        }
        seen.add(key);
        storage.set(player, seenKey(slot), String.join(",", seen));
        return true;
    }

    /**
     * Replaces the Quest in {@code slot} (1..3) with a new draw and resets its progress. Used when the
     * Quest is completed. Returns the new Quest, or empty (slot left empty) if none can be drawn.
     */
    public Optional<Quest> replace(UUID player, int slot) {
        requireSlot(slot);
        Quest quest = draw(player);
        if (quest == null) {
            storage.remove(player, key(slot));
            storage.remove(player, progressKey(slot));
            storage.remove(player, seenKey(slot));
            storage.remove(player, variantKey(slot));
            return Optional.empty();
        }
        write(player, slot, quest);
        return Optional.of(quest);
    }

    /** The player's Reroll Tokens. */
    public RerollTokens rerollTokens() {
        return rerollTokens;
    }

    /**
     * Spends one Reroll Token to replace the Quest in {@code slot} (1..3) with a new draw.
     * Returns empty, spending nothing, if the player has no Reroll Token or no Quest can be drawn.
     */
    public Optional<Quest> reroll(UUID player, int slot) {
        requireSlot(slot);
        if (rerollTokens.count(player) <= 0) {
            return Optional.empty();
        }
        Quest quest = draw(player);
        if (quest == null) {
            return Optional.empty();
        }
        rerollTokens.spend(player);
        write(player, slot, quest);
        return Optional.of(quest);
    }

    /** Objective size: base size × Tier multiplier, rounded up. */
    public int target(QuestType type, Rarity tier) {
        int size = (int) Math.ceil(type.baseSize() * config.questTierMultipliers().get(tier.ordinal()));
        return Math.min(size, type.maxSize());
    }

    /** Draws a Quest: a random eligible Job, one of its Quest Types, a Tier weighted by that Job's level. */
    Quest draw(UUID player) {
        Map<Job, List<QuestType>> eligible = new LinkedHashMap<>();
        Player online = Bukkit.getPlayer(player);
        for (QuestType type : types.all()) {
            Job job = type.job();
            if (progress.jobLevel(player, job) >= job.questMinLevel() && type.canBeDrawnFor(online)) {
                eligible.computeIfAbsent(job, j -> new ArrayList<>()).add(type);
            }
        }
        if (eligible.isEmpty()) {
            return null;
        }
        List<Job> jobs = new ArrayList<>(eligible.keySet());
        Job job = jobs.get(random.nextInt(jobs.size()));
        List<QuestType> candidates = eligible.get(job);
        QuestType type = candidates.get(random.nextInt(candidates.size()));
        Rarity tier = tierDraw.draw(progress.jobLevel(player, job), random);
        return quest(type, tier, pickVariant(type, online));
    }

    private Quest quest(QuestType type, Rarity tier, String variant) {
        return new Quest(type, tier, target(type, tier), variant);
    }

    /** A variant offered to {@code player}, any variant if none is (debug command). Null for a Type without. */
    private String pickVariant(QuestType type, Player player) {
        List<String> options = type.variantsFor(player);
        if (options.isEmpty()) {
            options = type.variants();
        }
        return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
    }

    private Quest read(UUID player, int slot) {
        String raw = storage.get(player, key(slot)).orElse(null);
        if (raw == null) {
            return null;
        }
        int colon = raw.indexOf(':');
        if (colon < 0) {
            return null;
        }
        QuestType type = types.find(raw.substring(0, colon)).orElse(null);
        Rarity tier = Rarity.fromId(raw.substring(colon + 1));
        if (type == null || tier == null) {
            return null;
        }
        String variant = null;
        if (!type.variants().isEmpty()) {
            variant = storage.get(player, variantKey(slot)).filter(type.variants()::contains).orElse(null);
            if (variant == null) {
                return null; // unknown variant: draw again
            }
        }
        return quest(type, tier, variant);
    }

    private void write(UUID player, int slot, Quest quest) {
        storage.set(player, key(slot), quest.type().id() + ":" + quest.tier().id());
        storage.remove(player, progressKey(slot)); // a new Quest starts at 0
        storage.remove(player, seenKey(slot));
        if (quest.variant() == null) {
            storage.remove(player, variantKey(slot));
        } else {
            storage.set(player, variantKey(slot), quest.variant());
        }
    }

    private static String key(int slot) {
        return "quest/slot/" + slot;
    }

    private static String progressKey(int slot) {
        return "quest/progress/" + slot;
    }

    private static String seenKey(int slot) {
        return "quest/seen/" + slot;
    }

    private static String variantKey(int slot) {
        return "quest/variant/" + slot;
    }

    private static void requireSlot(int slot) {
        if (slot < 1 || slot > SLOTS) {
            throw new IllegalArgumentException("Slot must be 1 to " + SLOTS + ", got " + slot);
        }
    }
}

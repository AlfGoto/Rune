package com.alfgoto.rune.wiki;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code quests/<job id>.json}: one file per Job that has Quest Types. The Quest Types with the objective
 * size at each Quest Tier, Quest Eligibility, the Tier rules and the Reroll Token rules. The internal
 * {@code test} Quest Type is left out.
 */
@AutoService(WikiExporter.class)
public final class QuestsExporter implements WikiExporter {

    /** The Quest Type used by tests, never shown to players. */
    private static final String TEST_TYPE = "test";

    /** One Reroll Token is earned per world day (CONTEXT.md, Reroll Token). */
    private static final int TOKENS_PER_WORLD_DAY = 1;

    @Override
    public String name() {
        return "quests";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        RuneConfig config = context.rune().config();
        Map<Job, List<QuestType>> byJob = new LinkedHashMap<>();
        for (QuestType type : context.rune().get(QuestTypeRegistry.class).registry().all()) {
            if (!type.id().equals(TEST_TYPE)) {
                byJob.computeIfAbsent(type.job(), j -> new ArrayList<>()).add(type);
            }
        }
        byJob.forEach((job, types) -> out.put("quests/" + job.id() + ".json", job(context, config, job, types)));
    }

    private static JsonObject job(WikiContext context, RuneConfig config, Job job, List<QuestType> types) {
        JsonObject json = new JsonObject();
        json.addProperty("job", job.id());
        json.addProperty("name", context.text(job.translationKey(), job.fallbackName()));
        json.addProperty("questMinJobLevel", job.questMinLevel());

        JsonArray typeList = new JsonArray();
        for (QuestType type : types) {
            JsonObject row = new JsonObject();
            row.addProperty("id", type.id());
            row.addProperty("name", name(context, type));
            row.addProperty("baseSize", type.baseSize());
            if (type.maxSize() != Integer.MAX_VALUE) {
                row.addProperty("maxSize", type.maxSize());
            }
            JsonArray objective = new JsonArray();
            for (Rarity tier : Rarity.values()) {
                JsonObject at = new JsonObject();
                at.addProperty("tier", tier.id());
                at.addProperty("target", target(config, type, tier));
                objective.add(at);
            }
            row.add("objective", objective);
            typeList.add(row);
        }
        json.add("questTypes", typeList);

        JsonArray tiers = new JsonArray();
        for (Rarity tier : Rarity.values()) {
            int i = tier.ordinal();
            JsonObject row = new JsonObject();
            row.addProperty("tier", tier.id());
            row.addProperty("name", context.text(tier.translationKey(), tier.englishName()));
            row.add("minJobLevel", WikiJson.number(config.questTierMinLevels().get(i)));
            row.add("multiplier", WikiJson.number(config.questTierMultipliers().get(i)));
            row.add("weightBase", WikiJson.number(config.questTierWeightBase().get(i)));
            row.add("weightPerJobLevel", WikiJson.number(config.questTierWeightPerLevel().get(i)));
            row.add("rewardJobXp", WikiJson.number(config.questRewardJobXp().get(i)));
            row.add("rewardAccountXp", WikiJson.number(config.questRewardAccountXp().get(i)));
            tiers.add(row);
        }
        json.add("tiers", tiers);

        JsonObject reroll = new JsonObject();
        reroll.addProperty("maxTokens", config.questMaxRerollTokens());
        reroll.addProperty("earnedPerWorldDay", TOKENS_PER_WORLD_DAY);
        json.add("rerollTokens", reroll);
        return json;
    }

    /** A name that changes with the Tier lists every value: "Kill from 15/20/25/30/35+ blocks". */
    private static String name(WikiContext context, QuestType type) {
        String text = context.text(type.translationKey(), type.fallbackName());
        if (type.nameValue(Rarity.COMMON) == null) {
            return text;
        }
        return text.formatted(String.join(
                "/", Arrays.stream(Rarity.values()).map(type::nameValue).toList()));
    }

    /** Same rule as {@code QuestBook.target}: base size x Tier multiplier, rounded up, capped. */
    static int target(RuneConfig config, QuestType type, Rarity tier) {
        int size = (int) Math.ceil(type.baseSize() * config.questTierMultipliers().get(tier.ordinal()));
        return Math.min(size, type.maxSize());
    }
}

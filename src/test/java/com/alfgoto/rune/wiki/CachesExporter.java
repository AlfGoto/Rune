package com.alfgoto.rune.wiki;

import com.alfgoto.rune.foundations.config.CacheConfig;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.caches.CacheDrops;
import com.alfgoto.rune.gameplay.caches.Caches;
import com.alfgoto.rune.gameplay.jobs.AccountXpReward;
import com.alfgoto.rune.gameplay.jobs.BlockAction;
import com.alfgoto.rune.gameplay.jobs.BlockActions;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobXpReward;
import com.alfgoto.rune.gameplay.quests.RerollTokenReward;
import com.alfgoto.rune.gameplay.rewards.LootRoller;
import com.alfgoto.rune.gameplay.rewards.LootTable;
import com.alfgoto.rune.gameplay.rewards.LootTableRegistry;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.gameplay.runes.RuneReward;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.UUID;

/**
 * {@code caches.json}: the {@code cache} loot table (the one {@code /rune loot roll cache} rolls), how each
 * Rarity shifts the odds and the quantity, and the drop chance and Milestone rules. Odds come from
 * {@link LootRoller#weight}, the same code as the game.
 */
@AutoService(WikiExporter.class)
public final class CachesExporter implements WikiExporter {

    private static final UUID NOBODY = new UUID(0, 0);

    @Override
    public String name() {
        return "caches";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        RuneConfig config = context.rune().config();
        LootRoller roller = context.rune().get(LootRoller.class);
        LootTable table = context.rune().get(LootTableRegistry.class).registry().get(Caches.TABLE);

        JsonObject root = new JsonObject();
        root.addProperty("table", table.id());

        JsonArray entries = new JsonArray();
        for (LootTable.Entry entry : table.entries()) {
            entries.add(entry(entry));
        }
        root.add("entries", entries);

        JsonArray rarities = new JsonArray();
        for (Rarity source : Rarity.values()) {
            rarities.add(source(context, config, roller, table, source));
        }
        root.add("rarities", rarities);

        root.add("dropRule", dropRule(context, config));
        root.add("milestoneRule", milestoneRule(config.caches()));
        out.put("caches.json", root);
    }

    private static JsonObject entry(LootTable.Entry entry) {
        JsonObject json = new JsonObject();
        Reward reward = entry.reward();
        if (reward instanceof RuneReward rune) {
            json.addProperty("kind", "rune");
            json.addProperty("runeRarity", rune.rarity().id());
        } else if (reward instanceof JobXpReward xp) {
            json.addProperty("kind", "job_xp");
            json.add("amount", WikiJson.number(xp.amount()));
        } else if (reward instanceof AccountXpReward xp) {
            json.addProperty("kind", "account_xp");
            json.add("amount", WikiJson.number(xp.amount()));
        } else if (reward instanceof RerollTokenReward token) {
            json.addProperty("kind", "reroll_token");
            json.addProperty("amount", token.amount());
        } else {
            json.addProperty("kind", reward.getClass().getSimpleName());
        }
        json.add("baseWeight", WikiJson.number(entry.baseWeight()));
        json.addProperty("entryRarity", entry.rarity().id());
        return json;
    }

    /** For a Cache (or Quest Tier) of this Rarity: boost, number of rolls, weight and chance of each entry. */
    private static JsonObject source(
            WikiContext context, RuneConfig config, LootRoller roller, LootTable table, Rarity source) {
        RollContext roll = RollContext.of(NOBODY, source);
        List<LootTable.Entry> entries = table.entries();
        double total = 0;
        double[] weights = new double[entries.size()];
        for (int i = 0; i < weights.length; i++) {
            weights[i] = roller.weight(entries.get(i), roll);
            total += weights[i];
        }
        JsonObject json = new JsonObject();
        json.addProperty("id", source.id());
        json.addProperty("name", context.text(source.translationKey(), source.englishName()));
        json.add("boost", WikiJson.number(config.rewardsRarityBoost().get(source.ordinal())));
        json.addProperty("rolls", roller.rolls(roll));
        JsonArray odds = new JsonArray();
        for (int i = 0; i < weights.length; i++) {
            JsonObject row = new JsonObject();
            row.addProperty("entry", i);
            row.add("weight", WikiJson.number(weights[i]));
            row.add("chancePercent", WikiJson.number(total > 0 ? weights[i] * 100 / total : 0));
            odds.add(row);
        }
        json.add("odds", odds);
        return json;
    }

    private static JsonObject dropRule(WikiContext context, RuneConfig config) {
        CacheConfig caches = config.caches();
        CacheDrops drops = new CacheDrops(caches);
        JsonObject json = new JsonObject();
        json.add("percentPerJobXp", WikiJson.number(caches.dropPercentPerXp()));
        json.addProperty("dropRarity", drops.dropRarity().id());
        json.add("jobBias", WikiJson.number(config.rewardsJobBias()));

        // Per Job: the lowest and highest drop chance of its Job Actions (chance = Job XP x percent / 100).
        BlockActions actions = context.rune().get(BlockActions.class);
        JsonObject perJob = new JsonObject();
        for (Job job : context.rune().get(JobRegistry.class).registry().all()) {
            double min = Double.MAX_VALUE;
            double max = 0;
            for (BlockAction action : actions.all().values()) {
                if (action.job().equals(job) && action.xp() > 0) {
                    min = Math.min(min, action.xp());
                    max = Math.max(max, action.xp());
                }
            }
            if (max > 0) {
                JsonObject row = new JsonObject();
                row.add("minChancePercent", WikiJson.number(drops.chance(min) * 100));
                row.add("maxChancePercent", WikiJson.number(drops.chance(max) * 100));
                perJob.add(job.id(), row);
            }
        }
        json.add("perJob", perJob);
        return json;
    }

    private static JsonObject milestoneRule(CacheConfig caches) {
        JsonObject json = new JsonObject();
        JsonArray table = new JsonArray();
        new java.util.TreeMap<>(caches.milestones()).forEach((level, rarity) -> {
            JsonObject row = new JsonObject();
            row.addProperty("level", level);
            row.addProperty("rarity", rarity);
            table.add(row);
        });
        json.add("table", table);
        json.addProperty("epicEvery", caches.epicEvery());
        json.addProperty("legendaryEvery", caches.legendaryEvery());
        return json;
    }
}

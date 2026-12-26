package com.alfgoto.rune.wiki;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.gameplay.caches.CacheDrops;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.BlockAction;
import com.alfgoto.rune.gameplay.jobs.BlockActions;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobUnlocks;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.jobs.PlannedJobs;
import com.alfgoto.rune.gameplay.jobs.Unlock;
import com.alfgoto.rune.gameplay.jobs.UnlockNode;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.TranslatableComponent;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/**
 * {@code jobs/<id>.json}: one file per Job in {@code PlannedJobs.IDS}, plus any other registered Job.
 * A planned Job that is not registered only has its id, name and status.
 */
@AutoService(WikiExporter.class)
public final class JobsExporter implements WikiExporter {

    /** The level curve and Milestone Caches are exported up to this Job Level. */
    static final int MAX_LEVEL = 100;

    @Override
    public String name() {
        return "jobs";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        JobRegistry jobs = context.rune().get(JobRegistry.class);
        BlockActions actions = context.rune().get(BlockActions.class);
        RuneConfig config = context.rune().config();
        CacheDrops caches = new CacheDrops(config.caches());
        LevelCurve curve = new LevelCurve(config.levelCurveBase(), config.levelCurveExponent());

        for (String id : PlannedJobs.IDS) {
            JsonObject json = base(context, id);
            if (jobs.registry().contains(id)) {
                playable(context, json, jobs.registry().get(id), actions, curve, caches);
            } else {
                json.addProperty("status", "planned");
            }
            out.put("jobs/" + id + ".json", json);
        }
        for (Job job : jobs.registry().all()) {
            if (!PlannedJobs.IDS.contains(job.id())) {
                JsonObject json = base(context, job.id());
                playable(context, json, job, actions, curve, caches);
                out.put("jobs/" + job.id() + ".json", json);
            }
        }
    }

    private static JsonObject base(WikiContext context, String id) {
        JsonObject json = new JsonObject();
        json.addProperty("id", id);
        String fallback = Character.toUpperCase(id.charAt(0)) + id.substring(1);
        json.addProperty("name", context.text("rune.job." + id, fallback));
        return json;
    }

    private static void playable(
            WikiContext context, JsonObject json, Job job, BlockActions actions, LevelCurve curve, CacheDrops caches) {
        json.addProperty("status", "playable");
        json.addProperty("description", context.text("rune.job." + job.id() + ".desc", ""));
        json.add("accountRate", WikiJson.number(job.accountRate()));

        JsonObject blockXp = new JsonObject();
        for (Map.Entry<Material, BlockAction> entry : actions.all().entrySet()) {
            if (entry.getValue().job().id().equals(job.id())) {
                String block = entry.getKey().getKey().getKey().toLowerCase(Locale.ROOT);
                blockXp.add(block, WikiJson.number(entry.getValue().xp()));
            }
        }
        json.add("blockXp", blockXp);
        xpRules(context.rune().plugin().getConfig(), job.id()).ifPresent(rules -> json.add("xpRules", rules));

        JsonArray levels = new JsonArray();
        for (int level = 1; level <= MAX_LEVEL; level++) {
            JsonObject row = new JsonObject();
            row.addProperty("level", level);
            row.add("xpToNext", WikiJson.number(curve.xpToNextLevel(level)));
            row.add("totalXp", WikiJson.number(curve.totalXpForLevel(level)));
            levels.add(row);
        }
        json.add("levels", levels);

        JsonArray milestones = new JsonArray();
        for (int level = 1; level <= MAX_LEVEL; level++) {
            int reached = level;
            caches.milestone(level).ifPresent(rarity -> {
                JsonObject row = new JsonObject();
                row.addProperty("level", reached);
                row.addProperty("rarity", rarity.id());
                milestones.add(row);
            });
        }
        json.add("milestoneCaches", milestones);
        json.add("unlocks", unlocks(context, job));
    }

    /**
     * The XP numbers of the Jobs that do not give XP per block: kills (Combat, Archery), catches (Fishing) and
     * distance (Agility). The site shows them, never types them. Empty for a block Job.
     */
    private static Optional<JsonObject> xpRules(ConfigurationSection config, String jobId) {
        JsonObject rules = new JsonObject();
        switch (jobId) {
            case "combat", "archery" -> {
                ConfigurationSection kill = config.getConfigurationSection("combat.kill-xp");
                rules.add("dangerBonusPercent", WikiJson.number(kill.getDouble("danger-bonus") * 100));
                rules.add("spawnerPercent", WikiJson.number(kill.getDouble("spawner-multiplier") * 100));
                rules.add("slimeMinSize", WikiJson.number(kill.getDouble("slime-min-size")));
                ConfigurationSection repeat = kill.getConfigurationSection("repeat");
                JsonObject repeatJson = new JsonObject();
                repeatJson.add("radius", WikiJson.number(repeat.getDouble("radius")));
                repeatJson.add("windowSeconds", WikiJson.number(repeat.getDouble("window-seconds")));
                repeatJson.add("freeKills", WikiJson.number(repeat.getDouble("free-kills")));
                repeatJson.add("stepPercent", WikiJson.number(repeat.getDouble("step") * 100));
                repeatJson.add("minPercent", WikiJson.number(repeat.getDouble("min-multiplier") * 100));
                rules.add("repeat", repeatJson);
                JsonObject mobs = new JsonObject();
                ConfigurationSection mobSection = kill.getConfigurationSection("mobs");
                for (String mob : mobSection.getKeys(false)) {
                    mobs.add(mob.toLowerCase(Locale.ROOT), WikiJson.number(mobSection.getDouble(mob)));
                }
                rules.add("mobXp", mobs);
            }
            case "fishing" -> {
                ConfigurationSection xp = config.getConfigurationSection("fishing.xp");
                JsonObject catches = new JsonObject();
                for (String key : xp.getKeys(false)) {
                    catches.add(key, WikiJson.number(xp.getDouble(key)));
                }
                rules.add("catchXp", catches);
            }
            case "agility" -> {
                ConfigurationSection area = config.getConfigurationSection("agility.small-area");
                rules.add("xpPerBlock", WikiJson.number(config.getDouble("agility.xp-per-block")));
                rules.add("areaRadius", WikiJson.number(area.getDouble("radius")));
                rules.add("fullXpSeconds", WikiJson.number(area.getDouble("full-xp-seconds")));
                rules.add(
                        "noXpSeconds",
                        WikiJson.number(area.getDouble("full-xp-seconds") + area.getDouble("fade-seconds")));
            }
            default -> {
                return Optional.empty();
            }
        }
        return Optional.of(rules);
    }

    /**
     * The unlocks of {@code job}: for each Job Level that unlocks something, what it unlocks. No Caches: every Job
     * gives them (they have their own page), so they are not a Job unlock.
     */
    private static JsonArray unlocks(WikiContext context, Job job) {
        RuneContext rune = context.rune();
        CacheDrops caches = new CacheDrops(rune.config().caches());
        List<UnlockNode> nodes = JobUnlocks.withoutCaches(JobUnlocks.build(
                job,
                rune.get(RecipeBook.class).all(),
                caches::milestone,
                rune.get(ItemRegistry.class)::get,
                MAX_LEVEL));
        JsonArray levels = new JsonArray();
        for (UnlockNode node : nodes) {
            JsonArray list = new JsonArray();
            for (Unlock unlock : node.unlocks()) {
                list.add(unlock(context, unlock));
            }
            JsonObject row = new JsonObject();
            row.addProperty("level", node.level());
            row.add("unlocks", list);
            levels.add(row);
        }
        return levels;
    }

    private static JsonObject unlock(WikiContext context, Unlock unlock) {
        TranslatableComponent name = (TranslatableComponent) unlock.name();
        String key = name.key();
        JsonObject json = new JsonObject();
        json.addProperty("kind", switch (unlock.kind()) {
            case RECIPE -> "recipe";
            case CACHE -> "milestone_cache";
        });
        // The translation key ends with the id: rune.item.<id>, rune.blueprint.<id>, rune.rarity.<id>.
        json.addProperty("id", key.substring(key.lastIndexOf('.') + 1));
        String fallback = name.fallback() == null ? key : name.fallback();
        json.addProperty("name", context.text(key, fallback));
        return json;
    }
}

package com.alfgoto.rune.wiki;

import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.visuals.lore.LoreLines;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code runes/<id>.json}: one file per Rune. Test Runes are not exported.
 */
@AutoService(WikiExporter.class)
public final class RunesExporter implements WikiExporter {

    /** The Ranks exported for a Rune with no Max Rank. */
    static final int OPEN_RANKS = 10;

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z][a-z0-9_]*)}");

    @Override
    public String name() {
        return "runes";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        RuneRegistry registry = context.rune().get(RuneRegistry.class);
        for (Rune rune : registry.all()) {
            if (rune.isTest()) {
                continue;
            }
            out.put("runes/" + rune.id() + ".json", file(context, registry, rune));
        }
    }

    private static JsonObject file(WikiContext context, RuneRegistry registry, Rune first) {
        List<Rune> runes = List.of(first);
        JsonObject json = new JsonObject();
        json.addProperty("id", first.id());
        json.addProperty("name", context.text("rune.item." + first.id(), first.item().fallbackName()));

        JsonArray jobs = new JsonArray();
        Set<String> jobIds = new TreeSet<>(context.rune().config().runeDrops().jobs(first.id()));
        first.job().ifPresent(job -> jobIds.add(job.id()));
        jobIds.forEach(jobs::add);
        json.add("jobs", jobs);
        json.addProperty("rarity", first.rarity().id());
        first.maxRank().ifPresent(max -> json.addProperty("maxRank", max));
        json.addProperty("kind", first.isActive() || first.hasOwnButton() ? "active" : "passive");

        Set<Fit> fits = EnumSet.noneOf(Fit.class);
        runes.forEach(r -> fits.addAll(r.fits()));
        json.add("fits", fits(fits));
        json.add("ranks", ranks(context, registry, first));

        // Job Caches and Quest rewards pick any non-test Rune of the rolled Rarity (RuneReward).
        JsonObject sources = new JsonObject();
        sources.addProperty("cacheRarity", first.rarity().id());
        first.job().ifPresent(job -> sources.addProperty("cacheJob", job.id()));
        json.add("sources", sources);

        return json;
    }

    private static JsonArray fits(Set<Fit> fits) {
        JsonArray array = new JsonArray();
        EnumSet.copyOf(fits).forEach(fit -> array.add(fit.id()));
        return array;
    }

    private static JsonArray ranks(WikiContext context, RuneRegistry registry, Rune rune) {
        int last = rune.maxRank().orElse(OPEN_RANKS);
        JsonArray ranks = new JsonArray();
        for (int rank = 1; rank <= last; rank++) {
            String key = rune.descriptionKey(rank);
            String template = context.english().has(key) ? context.english().get(key).getAsString() : null;
            Map<String, Double> values = rune.descriptionValues(rank);
            JsonObject row = new JsonObject();
            row.addProperty("rank", rank);
            row.add("value", WikiJson.number(values.get("value")));
            row.addProperty("capacityCost", registry.capacityCost(rune, rank));
            if (rune.isActive()) {
                row.add("cooldownSeconds", WikiJson.number(rune.cooldownSeconds(rank)));
            } else if (rune.hasOwnButton() && values.containsKey("recharge")) {
                row.add("cooldownSeconds", WikiJson.number(values.get("recharge")));
            }
            putPart(context, row, "power", rune, values);
            putPart(context, row, "price", rune, values);
            if (template != null) {
                String description = fill(template, values);
                if (description != null) {
                    row.addProperty("description", description);
                }
            }
            ranks.add(row);
        }
        return ranks;
    }

    /** {@code power} / {@code price}: the two halves of a Cursed Rune's description, for the wiki table. */
    private static void putPart(
            WikiContext context, JsonObject row, String part, Rune rune, Map<String, Double> values) {
        String key = "rune.item." + rune.id() + "." + part;
        if (context.english().has(key)) {
            String text = fill(context.english().get(key).getAsString(), values);
            if (text != null) {
                row.addProperty(part, text);
            }
        }
    }

    /** The template with each placeholder replaced like the tooltip does, or null if a value is missing. */
    private static String fill(String template, Map<String, Double> values) {
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Double value = values.get(m.group(1));
            if (value == null) {
                return null;
            }
            m.appendReplacement(out, Matcher.quoteReplacement(LoreLines.number(value)));
        }
        m.appendTail(out);
        return out.toString();
    }
}

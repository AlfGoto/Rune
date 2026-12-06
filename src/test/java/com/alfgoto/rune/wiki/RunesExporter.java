package com.alfgoto.rune.wiki;

import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.visuals.lore.LoreLines;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code runes/<id>.json}: one file per Rune. The variants Specialist: &lt;ore or wood&gt;, Affinity: &lt;place&gt;
 * and Sanctuary: &lt;biome&gt; are separate Runes in the registry; they are listed inside the file of their family
 * ({@code specialist.json}, {@code affinity.json}, {@code sanctuary.json}). Test Runes are not exported.
 */
@AutoService(WikiExporter.class)
public final class RunesExporter implements WikiExporter {

    /** The Ranks exported for a Rune with no Max Rank. */
    static final int OPEN_RANKS = 10;

    private static final Pattern VARIANT = Pattern.compile("(specialist|affinity|sanctuary)_(.+)");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z][a-z0-9_]*)}");

    @Override
    public String name() {
        return "runes";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        RuneRegistry registry = context.rune().get(RuneRegistry.class);
        Map<String, List<Rune>> families = new LinkedHashMap<>();
        for (Rune rune : registry.all()) {
            if (rune.isTest()) {
                continue;
            }
            Matcher variant = VARIANT.matcher(rune.id());
            String family = variant.matches() ? variant.group(1) : rune.id();
            families.computeIfAbsent(family, k -> new ArrayList<>()).add(rune);
        }
        for (Map.Entry<String, List<Rune>> family : families.entrySet()) {
            boolean variants = VARIANT.matcher(family.getValue().get(0).id()).matches();
            out.put(
                    "runes/" + family.getKey() + ".json",
                    file(context, registry, family.getKey(), family.getValue(), variants));
        }
    }

    private static JsonObject file(
            WikiContext context, RuneRegistry registry, String id, List<Rune> runes, boolean variants) {
        Rune first = runes.get(0);
        JsonObject json = new JsonObject();
        json.addProperty("id", id);
        String name = context.text("rune.item." + first.id(), first.item().fallbackName());
        int colon = name.indexOf(':');
        json.addProperty("name", variants && colon > 0 ? name.substring(0, colon) : name);

        JsonArray jobs = new JsonArray();
        runes.stream().flatMap(r -> r.job().stream()).map(j -> j.id()).distinct().sorted().forEach(jobs::add);
        json.add("jobs", jobs);
        json.addProperty("rarity", first.rarity().id());
        first.maxRank().ifPresent(max -> json.addProperty("maxRank", max));
        json.addProperty("kind", first.isActive() ? "active" : "passive");

        Set<Fit> fits = EnumSet.noneOf(Fit.class);
        runes.forEach(r -> fits.addAll(r.fits()));
        json.add("fits", fits(fits));
        json.add("ranks", ranks(context, registry, first));

        // Job Caches and Quest rewards pick any non-test Rune of the rolled Rarity (RuneReward).
        JsonObject sources = new JsonObject();
        sources.addProperty("cacheRarity", first.rarity().id());
        first.job().ifPresent(job -> sources.addProperty("cacheJob", job.id()));
        json.add("sources", sources);

        if (variants) {
            JsonArray list = new JsonArray();
            for (Rune rune : runes) {
                JsonObject variant = new JsonObject();
                variant.addProperty("id", rune.id());
                variant.addProperty("name", context.text("rune.item." + rune.id(), rune.item().fallbackName()));
                variant.addProperty("subject", rune.id().substring(rune.id().indexOf('_') + 1));
                variant.addProperty("subjectType", subjectType(rune));
                variant.add("fits", fits(rune.fits()));
                list.add(variant);
            }
            json.add("variants", list);
        }
        return json;
    }

    private static String subjectType(Rune rune) {
        if (rune.id().startsWith("affinity_")) {
            return "place";
        }
        if (rune.id().startsWith("sanctuary_")) {
            return "biome";
        }
        if (rune.fits().contains(Fit.SHOVEL) && !rune.fits().contains(Fit.PICKAXE)) {
            return "block";
        }
        return rune.fits().contains(Fit.AXE) ? "wood" : "ore";
    }

    private static JsonArray fits(Set<Fit> fits) {
        JsonArray array = new JsonArray();
        EnumSet.copyOf(fits).forEach(fit -> array.add(fit.id()));
        return array;
    }

    private static JsonArray ranks(WikiContext context, RuneRegistry registry, Rune rune) {
        int last = rune.maxRank().orElse(OPEN_RANKS);
        String key = "rune.item." + rune.id() + ".desc";
        String template = context.english().has(key) ? context.english().get(key).getAsString() : null;
        JsonArray ranks = new JsonArray();
        for (int rank = 1; rank <= last; rank++) {
            Map<String, Double> values = rune.descriptionValues(rank);
            JsonObject row = new JsonObject();
            row.addProperty("rank", rank);
            row.add("value", WikiJson.number(values.get("value")));
            row.addProperty("capacityCost", registry.capacityCost(rune, rank));
            if (rune.isActive()) {
                row.add("cooldownSeconds", WikiJson.number(rune.cooldownSeconds(rank)));
            }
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

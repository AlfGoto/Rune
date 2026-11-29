package com.alfgoto.rune.wiki;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.TreeMap;

/** Stable JSON: sorted keys, 2-space indent, final newline. Same input, same bytes. */
public final class WikiJson {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private WikiJson() {}

    /** A number without float noise: at most 4 decimals, whole numbers have no ".0". */
    public static JsonElement number(double value) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros();
        return new JsonPrimitive(rounded.scale() < 0 ? rounded.setScale(0) : rounded);
    }

    public static String render(JsonElement json) {
        return GSON.toJson(sorted(json)) + "\n";
    }

    private static JsonElement sorted(JsonElement json) {
        if (json.isJsonObject()) {
            Map<String, JsonElement> sorted = new TreeMap<>();
            json.getAsJsonObject().entrySet().forEach(e -> sorted.put(e.getKey(), sorted(e.getValue())));
            JsonObject out = new JsonObject();
            sorted.forEach(out::add);
            return out;
        }
        if (json.isJsonArray()) {
            JsonArray out = new JsonArray();
            json.getAsJsonArray().forEach(e -> out.add(sorted(e)));
            return out;
        }
        return json;
    }
}

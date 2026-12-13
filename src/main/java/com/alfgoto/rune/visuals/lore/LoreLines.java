package com.alfgoto.rune.visuals.lore;

import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.text.LangFiles;
import com.alfgoto.rune.visuals.menu.MenuFont;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Long lore lines: the text of a Rune description or a Trait, wrapped into lines no wider than
 * {@value #MAX_WIDTH} px (Minecraft never wraps tooltip lines itself).
 *
 * <p>Lore is translated on the client, so the wrapping is done per language when the resource pack is built:
 * for a text with key {@code K}, the pack gets {@code K.0 ... K.N-1}. {@code N} is the most lines any language
 * needs, so every language has the same number of lines, and each language is split balanced (lines of
 * similar width). The plugin computes the same thing at load ({@link #find}) and puts one lore line per part.
 *
 * <p>Sources, read from the language files:
 * <ul>
 *   <li>{@code rune.item.<id>.desc} and {@code rune.trait.<id>.desc}: templates with named placeholders
 *       such as {@code {value}}. A placeholder counts as the width of {@code 000.0}. In the pack they become
 *       positional arguments ({@code %1$s}), in the order of {@link #order}.
 *   <li>{@code rune.trait.<id>}: the Trait line, "Trait: <name>", under the key
 *       {@code rune.item.lore.trait.<id>}.
 * </ul>
 */
public final class LoreLines {

    /** The widest a tooltip line may be, in pixels of the vanilla font. */
    public static final int MAX_WIDTH = 160;

    private static final String PLACEHOLDER_SAMPLE = "000.0";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z][a-z0-9_]*)}");
    private static final Pattern DESCRIPTION_KEY = Pattern.compile("rune\\.(item|trait)\\.[a-z0-9_]+\\.desc");
    private static final Pattern TRAIT_KEY = Pattern.compile("rune\\.trait\\.([a-z0-9_]+)");
    private static final String TRAIT_LINE = "rune.item.lore.trait.";
    /** Words that must stay on the line of the word before them (French punctuation, percent sign). */
    private static final Set<String> STICKY = Set.of("%", ":", ";", "!", "?", "»");

    private static volatile Map<String, Wrapped> cache;
    private static volatile Map<String, JsonObject> languages;

    private LoreLines() {}

    /**
     * A wrapped text: its lines in every language, as the pack stores them.
     *
     * @param key the base key; the parts are {@code key.0 ... key.N-1}
     * @param placeholders the named placeholders, in {@link #order}: argument {@code i} is {@code %<i+1>$s}
     * @param parts language → the N lines, with positional arguments
     */
    public record Wrapped(String key, List<String> placeholders, Map<String, List<String>> parts) {

        /** The number of lines, the same in every language. */
        public int count() {
            return parts.values().iterator().next().size();
        }

        public String partKey(int index) {
            return key + "." + index;
        }

        /** Line {@code index} in English, used as the fallback of the lore line. */
        public String english(int index) {
            List<String> english = parts.get("en_us");
            return english == null ? "" : english.get(index);
        }
    }

    /** The wrapped text of {@code key}, or empty if no language file has it. */
    public static Optional<Wrapped> find(String key) {
        return Optional.ofNullable(all().get(key));
    }

    /** Every wrapped text, by base key. */
    public static Map<String, Wrapped> all() {
        Map<String, Wrapped> result = cache;
        if (result == null) {
            result = build();
            cache = result;
        }
        return result;
    }

    /** Adds the wrapped parts of every text to the merged language file of {@code language} (resource pack). */
    public static void addPackKeys(String language, JsonObject json) {
        for (Wrapped wrapped : all().values()) {
            List<String> lines = wrapped.parts().get(language);
            if (lines == null) {
                continue;
            }
            for (int i = 0; i < lines.size(); i++) {
                json.addProperty(wrapped.partKey(i), lines.get(i));
            }
        }
    }

    /**
     * Checks that every Rune description only uses placeholders its Rune provides. Returns one message per
     * problem, each naming the lang key. Empty if everything is fine.
     */
    public static List<String> validate(Collection<Rune> runes) {
        List<String> errors = new ArrayList<>();
        for (Rune rune : runes) {
            String key = rune.descriptionKey();
            find(key).ifPresent(wrapped -> errors.addAll(missing(key, wrapped.placeholders(), rune)));
            rune.toggleDescriptionKey().flatMap(LoreLines::find).ifPresent(wrapped ->
                    errors.addAll(missing(rune.toggleDescriptionKey().get(), wrapped.placeholders(), rune)));
        }
        return errors;
    }

    /**
     * Checks the Trait of every Rune Tool and Rune Armor piece in {@code items}: its {@code rune.trait.<id>.desc}
     * must exist (in every language) and only use placeholders the piece provides ({@code traitValues}). One
     * message per problem, each naming the lang key. Empty if everything is fine.
     */
    public static List<String> validateTraits(Collection<RuneItem> items) {
        List<String> errors = new ArrayList<>();
        for (RuneItem item : items) {
            Optional<String> trait = item.toolSpec().flatMap(ToolSpec::traitId);
            Map<String, Double> values =
                    item.toolSpec().map(ToolSpec::traitValues).orElse(Map.of());
            if (item.armorSpec().isPresent()) {
                trait = item.armorSpec().flatMap(ArmorSpec::traitId);
                values = item.armorSpec().get().traitValues();
            }
            if (trait.isEmpty()) {
                continue;
            }
            String key = "rune.trait." + trait.get() + ".desc";
            Optional<Wrapped> wrapped = find(key);
            if (wrapped.isEmpty()) {
                errors.add("Lang key '" + key + "' is missing (Trait of '" + item.id() + "')");
                continue;
            }
            for (String language : LangFiles.LANGUAGES) {
                if (!wrapped.get().parts().containsKey(language)) {
                    errors.add("Lang key '" + key + "' is missing in " + language);
                }
            }
            for (String name : wrapped.get().placeholders()) {
                if (!values.containsKey(name)) {
                    errors.add("Lang key '" + key + "' uses {" + name + "} but '" + item.id()
                            + "' does not provide it (it provides " + values.keySet() + ")");
                }
            }
        }
        return errors;
    }

    /** Errors for the placeholders of {@code key} that {@code rune} does not provide. */
    public static List<String> missing(String key, List<String> placeholders, Rune rune) {
        List<String> errors = new ArrayList<>();
        Set<String> provided = rune.descriptionNames();
        for (String name : placeholders) {
            if (!provided.contains(name)) {
                errors.add("Lang key '" + key + "' uses {" + name + "} but Rune '" + rune.id()
                        + "' does not provide it (it provides " + provided + ")");
            }
        }
        return errors;
    }

    /** The placeholder names of {@code text}, in {@link #order}, without duplicates. */
    public static List<String> placeholders(String text) {
        Set<String> names = new LinkedHashSet<>();
        Matcher m = PLACEHOLDER.matcher(text);
        while (m.find()) {
            names.add(m.group(1));
        }
        return order(names);
    }

    /** The fixed order of named values: {@code value}, {@code cooldown}, then the others alphabetically. */
    public static List<String> order(Collection<String> names) {
        List<String> sorted = new ArrayList<>(new LinkedHashSet<>(names));
        sorted.sort(Comparator.comparingInt((String n) -> n.equals("value") ? 0 : n.equals("cooldown") ? 1 : 2)
                .thenComparing(Comparator.naturalOrder()));
        return sorted;
    }

    /** A number for a description: no trailing {@code .0}, at most one decimal (8 → 8, 12.5 → 12.5). */
    public static String number(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return BigDecimal.valueOf(rounded).stripTrailingZeros().toPlainString();
    }

    /** The width in pixels of one line of {@code template}; each placeholder counts as {@code 000.0}. */
    public static int width(String template) {
        return MenuFont.NORMAL.width(PLACEHOLDER.matcher(template).replaceAll(PLACEHOLDER_SAMPLE));
    }

    /** The fewest lines {@code template} needs to stay within {@link #MAX_WIDTH} (a too-long word stays alone). */
    public static int linesNeeded(String template) {
        List<String> words = words(template);
        int lines = 1;
        String current = "";
        for (String word : words) {
            String next = current.isEmpty() ? word : current + " " + word;
            if (!current.isEmpty() && width(next) > MAX_WIDTH) {
                lines++;
                current = word;
            } else {
                current = next;
            }
        }
        return lines;
    }

    /**
     * Splits {@code template} into exactly {@code lines} lines, balanced: it minimises the widest line, then
     * the sum of the squared widths. If there are fewer words than lines, the last lines are empty.
     */
    public static List<String> split(String template, int lines) {
        if (lines < 1) {
            throw new IllegalArgumentException("lines must be at least 1");
        }
        List<String> words = words(template);
        int m = words.size();
        int n = Math.min(lines, Math.max(m, 1));
        long[][] maxW = new long[n + 1][m + 1];
        long[][] sumSq = new long[n + 1][m + 1];
        int[][] from = new int[n + 1][m + 1];
        for (long[] row : maxW) {
            Arrays.fill(row, Long.MAX_VALUE);
        }
        maxW[0][0] = 0;
        for (int k = 1; k <= n; k++) {
            for (int j = k; j <= m; j++) {
                for (int i = k - 1; i < j; i++) {
                    if (maxW[k - 1][i] == Long.MAX_VALUE) {
                        continue;
                    }
                    long w = width(String.join(" ", words.subList(i, j)));
                    long max = Math.max(maxW[k - 1][i], w);
                    long squares = sumSq[k - 1][i] + w * w;
                    if (max < maxW[k][j] || (max == maxW[k][j] && squares < sumSq[k][j])) {
                        maxW[k][j] = max;
                        sumSq[k][j] = squares;
                        from[k][j] = i;
                    }
                }
            }
        }
        List<String> out = new ArrayList<>();
        int j = m;
        for (int k = n; k >= 1; k--) {
            int i = from[k][j];
            out.add(0, String.join(" ", words.subList(i, j)));
            j = i;
        }
        while (out.size() < lines) {
            out.add("");
        }
        return out;
    }

    /** {@code template} words, with sticky punctuation glued to the word before it. */
    private static List<String> words(String template) {
        List<String> words = new ArrayList<>();
        for (String word : template.strip().split(" +")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!words.isEmpty() && STICKY.contains(word)) {
                words.set(words.size() - 1, words.get(words.size() - 1) + " " + word);
            } else {
                words.add(word);
            }
        }
        return words;
    }

    /** One template line as a pack string: {@code {name}} becomes {@code %<i>$s}, a literal {@code %} becomes {@code %%}. */
    static String positional(String line, List<String> order) {
        StringBuilder out = new StringBuilder();
        Matcher m = PLACEHOLDER.matcher(line);
        int last = 0;
        while (m.find()) {
            out.append(line.substring(last, m.start()).replace("%", "%%"))
                    .append('%')
                    .append(order.indexOf(m.group(1)) + 1)
                    .append("$s");
            last = m.end();
        }
        out.append(line.substring(last).replace("%", "%%"));
        return out.toString();
    }

    /**
     * Wraps {@code textByLanguage} (language → template) into a {@link Wrapped}: N lines in every language.
     * Exposed for tests and for {@link #all}.
     */
    public static Wrapped wrap(String key, Map<String, String> textByLanguage) {
        Set<String> names = new LinkedHashSet<>();
        int lines = 1;
        for (String text : textByLanguage.values()) {
            names.addAll(placeholders(text));
            lines = Math.max(lines, linesNeeded(text));
        }
        List<String> order = order(names);
        Map<String, List<String>> parts = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : textByLanguage.entrySet()) {
            List<String> positional = new ArrayList<>();
            for (String line : split(entry.getValue(), lines)) {
                positional.add(positional(line, order));
            }
            parts.put(entry.getKey(), List.copyOf(positional));
        }
        return new Wrapped(key, order, parts);
    }

    /**
     * Groups {@code itemKeys} (lang keys of short names, e.g. fits) into lines after {@code prefixKey} (e.g.
     * "Fits: %s"), joined by commas, so that no line is wider than {@link #MAX_WIDTH} in any language. The
     * widest language decides, so every language has the same lines.
     */
    public static List<List<String>> wrapList(String prefixKey, List<String> itemKeys) {
        List<List<String>> lines = new ArrayList<>();
        List<String> current = new ArrayList<>();
        for (String key : itemKeys) {
            List<String> candidate = new ArrayList<>(current);
            candidate.add(key);
            // Count the trailing comma of a line that is not the last one.
            if (!current.isEmpty() && !fits(prefixKey, candidate, lines.isEmpty(), true)) {
                lines.add(current);
                current = new ArrayList<>();
            }
            current.add(key);
        }
        if (!current.isEmpty()) {
            lines.add(current);
        }
        return lines;
    }

    /** True if the line {@code items} is within {@link #MAX_WIDTH} in every language. */
    private static boolean fits(String prefixKey, List<String> items, boolean first, boolean comma) {
        for (String language : LangFiles.LANGUAGES) {
            List<String> names = new ArrayList<>();
            for (String item : items) {
                names.add(text(language, item));
            }
            String line = String.join(", ", names) + (comma ? "," : "");
            if (first) {
                line = text(language, prefixKey).replace("%s", line);
            }
            if (width(line) > MAX_WIDTH) {
                return false;
            }
        }
        return true;
    }

    private static String text(String language, String key) {
        JsonElement value = lang(language).get(key);
        return value == null ? "" : value.getAsString();
    }

    private static JsonObject lang(String language) {
        Map<String, JsonObject> loaded = languages;
        if (loaded == null) {
            Map<String, JsonObject> fresh = new TreeMap<>();
            try {
                for (String l : LangFiles.LANGUAGES) {
                    fresh.put(l, LangFiles.merged(l));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            loaded = fresh;
            languages = loaded;
        }
        return loaded.get(language);
    }

    private static Map<String, Wrapped> build() {
        Map<String, Map<String, String>> sources = new TreeMap<>();
        for (String language : LangFiles.LANGUAGES) {
            JsonObject json = lang(language);
            String traitPattern = json.has("rune.item.lore.trait")
                    ? json.get("rune.item.lore.trait").getAsString()
                    : "Trait: %s";
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue().getAsString();
                Matcher trait = TRAIT_KEY.matcher(key);
                if (DESCRIPTION_KEY.matcher(key).matches()) {
                    sources.computeIfAbsent(key, k -> new LinkedHashMap<>()).put(language, value);
                } else if (trait.matches()) {
                    sources.computeIfAbsent(TRAIT_LINE + trait.group(1), k -> new LinkedHashMap<>())
                            .put(language, traitPattern.replace("%s", value));
                }
            }
        }
        Map<String, Wrapped> result = new TreeMap<>();
        sources.forEach((key, texts) -> result.put(key, wrap(key, texts)));
        return result;
    }
}

package com.alfgoto.rune.wiki;

import com.alfgoto.rune.foundations.config.StructureLootConfig;
import com.alfgoto.rune.foundations.registry.TestContent;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.fishing.FishedRelic;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ArmorStats;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.visuals.lore.LoreLines;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code tools/<id>.json}, {@code armor/<id>.json} and {@code components/<id>.json}: one file per Rune Tool, Rune
 * Armor piece and Component. Relics and Fused Relics are exported like the rest. Test items are left out.
 *
 * <p>Upgrade lines are derived from the recipes: an item whose recipe consumes another Rune Tool or Rune Armor piece
 * upgrades from it. A Component is any non-gear item that a recipe makes. Evolve is not exported until the first
 * Evolution exists.
 */
@AutoService(WikiExporter.class)
public final class GearExporter implements WikiExporter {

    /** Legendary Quest rewards live in the structure-loot tables {@code rune:quests/<job>} (QuestTracker.relicTable). */
    private static final String QUEST_TABLE_PREFIX = "rune:quests/";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z][a-z0-9_]*)}");
    /** The Trident has no recipe and no loot table: it replaces the vanilla trident, and its kills are Combat. */
    private static final String TRIDENT_JOB = "combat";
    private static final String TRIDENT_NOTE = "It cannot be crafted. Every trident you get is this one: "
            + "from Drowned, chests, vaults and trial spawners.";

    @Override
    public String name() {
        return "gear";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        ItemRegistry items = context.rune().get(ItemRegistry.class);
        RecipeBook book = context.rune().get(RecipeBook.class);
        Model model = new Model(context, items, book);

        for (RuneItem item : items.all()) {
            if (TestContent.isTest(item.id())) {
                continue;
            }
            if (item.toolSpec().isPresent()) {
                out.put("tools/" + item.id() + ".json", model.tool(item));
            } else if (item.armorSpec().isPresent()) {
                out.put("armor/" + item.id() + ".json", model.armor(item));
            } else if (model.recipeOf(item.id()) != null) {
                out.put("components/" + item.id() + ".json", model.component(item));
            }
        }
    }

    /** The data shared by every file: who consumes whom, and where each piece comes from. */
    private static final class Model {
        private final WikiContext context;
        private final ItemRegistry items;
        private final ToolMastery mastery;
        private final Map<String, CraftingRecipe> recipes = new TreeMap<>();
        /** Item id to the ids of the items whose recipe consumes it. */
        private final Map<String, TreeSet<String>> usedBy = new TreeMap<>();

        Model(WikiContext context, ItemRegistry items, RecipeBook book) {
            this.context = context;
            this.items = items;
            this.mastery = context.rune().get(ToolMastery.class);
            for (CraftingRecipe recipe : book.all()) {
                recipes.putIfAbsent(recipe.result(), recipe);
                for (Ingredient ingredient : recipe.ingredients().values()) {
                    if (ingredient.isRune()) {
                        usedBy.computeIfAbsent(ingredient.itemId(), k -> new TreeSet<>())
                                .add(recipe.result());
                    }
                }
            }
        }

        CraftingRecipe recipeOf(String id) {
            return recipes.get(id);
        }

        private boolean isGear(String id) {
            return items.find(id).map(i -> i.tool() != null || i.armor() != null).orElse(false);
        }

        private boolean isTrident(RuneItem item) {
            return items.toolStats(item).map(stats -> stats.kind() == ToolKind.TRIDENT).orElse(false);
        }

        private String name(RuneItem item) {
            return context.text(item.translationKey(), item.fallbackName());
        }

        // ---- tools -------------------------------------------------------------------------------------------

        JsonObject tool(RuneItem item) {
            ToolStats stats = items.toolStats(item).orElseThrow();
            ToolSpec spec = item.toolSpec().orElseThrow();
            JsonObject json = gear(item, "tool");
            json.addProperty("toolType", stats.kind().name().toLowerCase(Locale.ROOT));
            json.addProperty("harvestTier", stats.tier().id());
            json.add("speed", WikiJson.number(stats.speed()));
            json.addProperty("durability", stats.durability());
            json.addProperty("capacity", stats.capacity());
            json.addProperty("runeSlots", stats.slots());
            json.add("mastery", mastery(item, stats));
            trait(json, spec.traitId().orElse(null), spec.traitValues());
            return json;
        }

        private JsonObject mastery(RuneItem item, ToolStats stats) {
            int per = mastery.actionsPerCapacity(item, stats.kind());
            JsonObject json = new JsonObject();
            if (per <= 0) {
                json.addProperty("enabled", false);
                return json;
            }
            json.addProperty("enabled", true);
            String counts = switch (stats.kind()) {
                case PICKAXE -> "ores mined";
                case HOE -> "crops harvested";
                case SHOVEL -> "natural blocks dug";
                case SWORD, DAGGER, TRIDENT, BOW, CROSSBOW, WAND -> "kills";
                case FISHING_ROD -> "catches";
                default -> "logs cut";
            };
            json.addProperty("counts", mastery.hasOwn(item) ? "pumpkins and melons" : counts);
            json.addProperty("actionsPerCapacity", per);
            json.addProperty("maxBonus", mastery.maxBonus(stats.capacity()));
            return json;
        }

        // ---- armor -------------------------------------------------------------------------------------------

        JsonObject armor(RuneItem item) {
            ArmorStats stats = items.armorStats(item).orElseThrow();
            ArmorSpec spec = item.armorSpec().orElseThrow();
            JsonObject json = gear(item, "armor");
            json.addProperty("slot", stats.kind().id());
            json.addProperty("protection", stats.defense());
            json.add("toughness", WikiJson.number(stats.toughness()));
            json.addProperty("durability", stats.durability());
            json.addProperty("capacity", stats.capacity());
            json.addProperty("runeSlots", stats.slots());
            trait(json, spec.traitId().orElse(null), spec.traitValues());
            return json;
        }

        // ---- shared by tools and armor -----------------------------------------------------------------------

        private JsonObject gear(RuneItem item, String kind) {
            JsonObject json = new JsonObject();
            json.addProperty("id", item.id());
            json.addProperty("name", name(item));
            json.addProperty("kind", kind);
            json.addProperty("rarity", item.rarity().id());

            CraftingRecipe recipe = recipes.get(item.id());
            List<StructureLootConfig.Entry> found = structureSources(item.id(), false);
            Optional<String> job = recipe != null
                    ? Optional.of(recipe.job().id())
                    : found.stream().map(StructureLootConfig.Entry::job).findFirst()
                            .or(() -> fished(item.id()).map(relic -> relic.job().id()))
                            .or(() -> isTrident(item) ? Optional.of(TRIDENT_JOB) : Optional.empty());
            job.ifPresent(j -> json.addProperty("job", j));

            List<String> upgradesFrom = new ArrayList<>();
            if (recipe != null) {
                recipe.ingredients().values().stream()
                        .filter(Ingredient::isRune)
                        .map(Ingredient::itemId)
                        .filter(this::isGear)
                        .distinct()
                        .sorted()
                        .forEach(upgradesFrom::add);
            }
            boolean consumesRelic = upgradesFrom.stream().anyMatch(id -> recipes.get(id) == null);
            String category;
            if (recipe == null) {
                // A Relic is always Legendary; any other found-only piece (the Trident) is a standard one.
                category = item.rarity() == Rarity.LEGENDARY ? "relic" : "standard";
            } else if (consumesRelic) {
                category = "fused_relic";
            } else if (item.rarity() == Rarity.LEGENDARY) {
                category = "craftable_legendary";
            } else {
                category = "standard";
            }
            json.addProperty("category", category);

            json.add("upgradesFrom", refs(upgradesFrom));
            TreeSet<String> into = new TreeSet<>();
            usedBy.getOrDefault(item.id(), new TreeSet<>()).stream()
                    .filter(this::isGear)
                    .forEach(into::add);
            json.add("upgradesInto", refs(into));

            if (recipe != null) {
                json.add("recipe", recipe(recipe));
            }
            json.add("unlock", unlock(item, recipe, found));
            return json;
        }

        private void trait(JsonObject json, String traitId, Map<String, Double> values) {
            if (traitId == null) {
                return;
            }
            JsonObject trait = new JsonObject();
            trait.addProperty("id", traitId);
            String readable = traitId.replace('_', ' ');
            trait.addProperty("name", Character.toUpperCase(readable.charAt(0)) + readable.substring(1));
            String key = "rune.trait." + traitId;
            if (context.english().has(key)) {
                trait.addProperty("description", fill(traitId, context.english().get(key).getAsString(), values));
            }
            json.add("trait", trait);
        }

        /** The template with each placeholder replaced like the tooltip does. A missing value fails the export. */
        private static String fill(String traitId, String template, Map<String, Double> values) {
            Matcher m = PLACEHOLDER.matcher(template);
            StringBuilder out = new StringBuilder();
            while (m.find()) {
                Double value = values.get(m.group(1));
                if (value == null) {
                    throw new IllegalStateException(
                            "Trait " + traitId + " has no value for placeholder " + m.group(1));
                }
                m.appendReplacement(out, Matcher.quoteReplacement(LoreLines.number(value)));
            }
            m.appendTail(out);
            return out.toString();
        }

        // ---- recipe and unlock -------------------------------------------------------------------------------

        private JsonArray refs(Iterable<String> ids) {
            JsonArray array = new JsonArray();
            for (String id : ids) {
                JsonObject ref = new JsonObject();
                ref.addProperty("id", id);
                ref.addProperty("name", items.find(id).map(this::name).orElse(id));
                array.add(ref);
            }
            return array;
        }

        /** Ingredients with counts (symbols in the shape), Components by id. Sorted: Rune items first, then vanilla. */
        private JsonObject recipe(CraftingRecipe recipe) {
            Map<String, Integer> runeCounts = new TreeMap<>();
            Map<String, Integer> vanillaCounts = new TreeMap<>();
            for (String row : recipe.shape()) {
                for (char symbol : row.toCharArray()) {
                    if (symbol == ' ') {
                        continue;
                    }
                    Ingredient ingredient = recipe.ingredients().get(symbol);
                    if (ingredient.isRune()) {
                        runeCounts.merge(ingredient.itemId(), 1, Integer::sum);
                    } else {
                        vanillaCounts.merge(ingredient.material().getKey().getKey(), 1, Integer::sum);
                    }
                }
            }
            JsonArray ingredients = new JsonArray();
            runeCounts.forEach((id, count) -> {
                JsonObject row = new JsonObject();
                row.addProperty("type", "item");
                row.addProperty("id", id);
                row.addProperty("name", items.find(id).map(this::name).orElse(id));
                row.addProperty("count", count);
                ingredients.add(row);
            });
            vanillaCounts.forEach((id, count) -> {
                JsonObject row = new JsonObject();
                row.addProperty("type", "vanilla");
                row.addProperty("id", id);
                row.addProperty("count", count);
                ingredients.add(row);
            });
            JsonObject json = new JsonObject();
            json.addProperty("amount", recipe.amount());
            JsonArray shape = new JsonArray();
            recipe.shape().forEach(shape::add);
            json.add("shape", shape);
            json.add("ingredients", ingredients);
            return json;
        }

        /** The fishing loot entry of a Relic that is fished up, if this item is one. */
        private Optional<FishedRelic> fished(String id) {
            return context.rune().get(FishingLoot.class).entries(FishingLoot.Kind.RELICS).stream()
                    .map(entry -> entry.reward())
                    .filter(FishedRelic.class::isInstance)
                    .map(FishedRelic.class::cast)
                    .filter(relic -> relic.itemId().equals(id))
                    .findFirst();
        }

        /** The "found" sources of a Relic: structure chests and Quests, then fishing. */
        private JsonArray relicSources(String id, List<StructureLootConfig.Entry> entries) {
            JsonArray array = sources(entries);
            fished(id).ifPresent(relic -> {
                JsonObject row = new JsonObject();
                row.addProperty("table", "fishing");
                row.addProperty("via", "fishing");
                row.add("chancePercent", WikiJson.number(
                        context.rune().plugin().getConfig().getDouble("fishing.loot.kinds.relics")));
                row.addProperty("job", relic.job().id());
                row.addProperty("minJobLevel", relic.minLevel());
                array.add(row);
            });
            return array;
        }

        /** Where a Blueprint comes from: structure chests and Quests. A rod Blueprint is fished up. */
        private JsonArray blueprintSources(RuneItem item, List<StructureLootConfig.Entry> entries) {
            JsonArray array = sources(entries);
            boolean rod = item.toolSpec().map(spec -> spec.kind() == ToolKind.FISHING_ROD).orElse(false);
            if (rod) {
                JsonObject row = new JsonObject();
                row.addProperty("table", "fishing");
                row.addProperty("via", "fishing");
                row.add("chancePercent", WikiJson.number(
                        context.rune().plugin().getConfig().getDouble("fishing.loot.kinds.blueprints")));
                row.addProperty("job", "fishing");
                row.addProperty("minJobLevel", 1);
                array.add(row);
            }
            return array;
        }

        private List<StructureLootConfig.Entry> structureSources(String id, boolean blueprint) {
            return context.rune().config().structureLoot().entries().stream()
                    .filter(e -> e.blueprint() == blueprint && e.id().equals(id))
                    .sorted(Comparator.comparing(StructureLootConfig.Entry::table)
                            .thenComparing(StructureLootConfig.Entry::structure))
                    .toList();
        }

        private JsonArray sources(List<StructureLootConfig.Entry> entries) {
            JsonArray array = new JsonArray();
            for (StructureLootConfig.Entry entry : entries) {
                JsonObject row = new JsonObject();
                row.addProperty("table", entry.table());
                row.addProperty("via", entry.table().startsWith(QUEST_TABLE_PREFIX) ? "quest" : "chest");
                row.add("chancePercent", WikiJson.number(entry.chance() * 100));
                row.addProperty("job", entry.job());
                row.addProperty("minJobLevel", entry.minLevel());
                if (!entry.structure().isEmpty()) {
                    row.addProperty("structure", entry.structure());
                }
                array.add(row);
            }
            return array;
        }

        private JsonObject unlock(RuneItem item, CraftingRecipe recipe, List<StructureLootConfig.Entry> relicSources) {
            JsonObject json = new JsonObject();
            if (recipe == null) {
                // A Relic: found only, in the loot tables of config.yml (structure-loot).
                json.addProperty("type", "found");
                json.add("sources", relicSources(item.id(), relicSources));
                if (isTrident(item)) {
                    json.addProperty("note", TRIDENT_NOTE);
                }
            } else if (recipe.blueprint()) {
                json.addProperty("type", "blueprint");
                json.addProperty("blueprint", recipe.id());
                json.add("sources", blueprintSources(item, structureSources(recipe.id(), true)));
            } else {
                json.addProperty("type", "job_level");
                json.addProperty("job", recipe.job().id());
                json.addProperty("level", recipe.level());
            }
            return json;
        }

        // ---- components --------------------------------------------------------------------------------------

        JsonObject component(RuneItem item) {
            CraftingRecipe recipe = recipes.get(item.id());
            JsonObject json = new JsonObject();
            json.addProperty("id", item.id());
            json.addProperty("name", name(item));
            json.addProperty("rarity", item.rarity().id());
            json.addProperty("job", recipe.job().id());
            json.add("recipe", recipe(recipe));
            json.add("unlock", unlock(item, recipe, List.of()));
            json.add("usedBy", refs(usedBy.getOrDefault(item.id(), new TreeSet<>())));
            return json;
        }
    }
}

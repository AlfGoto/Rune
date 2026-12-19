package com.alfgoto.rune.gameplay.crafting;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * One armor line (D7): 4 pieces (helmet, chestplate, leggings, boots) x 5 Rarities = 20 pieces, declared from one
 * table. Build it with {@link #named}, then {@link #register} once.
 *
 * <p>The table:
 * <ul>
 *   <li><b>ids</b>: {@code <line>_<rarity>_<piece>}, e.g. {@code bulwark_rare_boots}. A line named {@code test}
 *       makes test content ({@code TestContent}): hidden from the recipe book and from loot.
 *   <li><b>Trait per piece</b>: {@link #trait} gives the effect id the piece's Trait adds. Its value per Rarity is read
 *       from config {@code traits.<line>_<piece>.<rarity>} (e.g. {@code traits.bulwark_boots.rare}). The Trait id is
 *       {@code <line>_<piece>} (lang key {@code rune.trait.<line>_<piece>}, Trait text with {@code {value}}).
 *   <li><b>protection</b>: from the Rarity table of {@code armor.*} in config, unless {@link #defense} overrides a piece.
 *   <li><b>Upgrade chain</b>: the Common piece is crafted from {@link #materials} (the vanilla armor shape); every
 *       higher Rarity is an Upgrade of the same piece one Rarity below plus that Rarity's materials. The old piece is
 *       an ingredient, so its Runes carry over (extra Runes go back to the inventory). That is 4 + 16 recipes (fewer with {@link #upTo}).
 * </ul>
 * <b>No set bonus</b> (D7): each piece only has its own Trait.
 */
public final class ArmorLine {

    /** Rarities in order, the Upgrade chain follows it. */
    private static final Rarity[] RARITIES = Rarity.values();

    /** The vanilla armor shapes; {@code M} = material. */
    private static final Map<ArmorKind, List<String>> BASE_SHAPES = Map.of(
            ArmorKind.HELMET, List.of("MMM", "M M"),
            ArmorKind.CHESTPLATE, List.of("M M", "MMM", "MMM"),
            ArmorKind.LEGGINGS, List.of("MMM", "M M", "M M"),
            ArmorKind.BOOTS, List.of("M M", "M M"));

    /** The Upgrade shapes: {@code P} = the previous piece, {@code M} = material. */
    private static final Map<ArmorKind, List<String>> UPGRADE_SHAPES = Map.of(
            ArmorKind.HELMET, List.of("MMM", "MPM"),
            ArmorKind.CHESTPLATE, List.of("MPM", "MMM", "MMM"),
            ArmorKind.LEGGINGS, List.of("MMM", "MPM", "M M"),
            ArmorKind.BOOTS, List.of("MPM", "M M"));

    private final String line;
    private final Job job;
    private final Map<ArmorKind, String> traitEffects = new EnumMap<>(ArmorKind.class);
    private final Map<ArmorKind, int[]> defenses = new EnumMap<>(ArmorKind.class);
    private final Map<Rarity, Ingredient> materials = new EnumMap<>(Rarity.class);
    private final Map<Rarity, List<Ingredient>> rareMaterials = new EnumMap<>(Rarity.class);
    private final Map<Rarity, Integer> levels = new EnumMap<>(Rarity.class);
    private Rarity highest = Rarity.LEGENDARY;
    private Function<Rarity, String> equipment = rarity -> null;
    private BiFunction<ArmorKind, Rarity, String> model = (kind, rarity) -> {
        throw new IllegalStateException("ArmorLine needs a model");
    };

    private ArmorLine(String line, Job job) {
        this.line = Objects.requireNonNull(line, "line");
        this.job = Objects.requireNonNull(job, "job");
        levels.put(Rarity.COMMON, 1); // Common pieces are Starter Recipes (D7)
    }

    /** A new line. {@code job} unlocks its recipes (one Job per line, D7). */
    public static ArmorLine named(String line, Job job) {
        return new ArmorLine(line, job);
    }

    /** The id of a piece: {@code <line>_<rarity>_<piece>}. */
    public static String pieceId(String line, Rarity rarity, ArmorKind kind) {
        return line + "_" + rarity.id() + "_" + kind.id();
    }

    /** The id of a piece's Trait (the same at every Rarity): {@code <line>_<piece>}. */
    public static String traitId(String line, ArmorKind kind) {
        return line + "_" + kind.id();
    }

    /** The model (item definition of the pack) of every piece. */
    public ArmorLine model(String model) {
        this.model = (kind, rarity) -> model;
        return this;
    }

    /** The model of each piece. */
    public ArmorLine model(BiFunction<ArmorKind, Rarity, String> model) {
        this.model = Objects.requireNonNull(model, "model");
        return this;
    }

    /** The Trait of a piece: it adds {@code effectId}, worth the config value of its Rarity. */
    public ArmorLine trait(ArmorKind kind, String effectId) {
        traitEffects.put(kind, Objects.requireNonNull(effectId, "effectId"));
        return this;
    }

    /** Overrides the protection (armor points) of a piece, one value per Rarity (Common first). */
    public ArmorLine defense(ArmorKind kind, int... perRarity) {
        if (perRarity.length != RARITIES.length) {
            throw new IllegalArgumentException("Defense needs " + RARITIES.length + " values, got " + perRarity.length);
        }
        defenses.put(kind, perRarity.clone());
        return this;
    }

    /** The ingredient of a Rarity's recipes (the 8 to 5 cells of the shape that are not the previous piece). */
    public ArmorLine materials(Rarity rarity, Ingredient material) {
        materials.put(Objects.requireNonNull(rarity, "rarity"), Objects.requireNonNull(material, "material"));
        return this;
    }

    /**
     * Rare materials (Finds, D9) of a Rarity: each one replaces one material cell of every recipe of that Rarity
     * (counted from the last cell), one item each. Never more than 3.
     */
    public ArmorLine rareMaterials(Rarity rarity, Ingredient... rare) {
        if (rare.length == 0 || rare.length > 3) {
            throw new IllegalArgumentException("1 to 3 rare materials, got " + rare.length);
        }
        rareMaterials.put(Objects.requireNonNull(rarity, "rarity"), List.of(rare));
        return this;
    }

    /** The Job Level that unlocks a Rarity. Common is always 1 (Starter Recipe). */
    public ArmorLine level(Rarity rarity, int level) {
        if (rarity == Rarity.COMMON) {
            throw new IllegalArgumentException("Common pieces are Starter Recipes: level 1");
        }
        levels.put(rarity, level);
        return this;
    }

    /**
     * The highest Rarity this line has for now (default Legendary). A line built in steps (Common to Rare first)
     * only declares materials, levels and Traits up to it; the later ticket just removes the call.
     */
    /** The worn-layer equipment asset of each Rarity (e.g. {@code rune:bulwark_common}); the default is the vanilla look. */
    public ArmorLine equipment(Function<Rarity, String> equipment) {
        this.equipment = Objects.requireNonNull(equipment, "equipment");
        return this;
    }

    public ArmorLine upTo(Rarity highest) {
        this.highest = Objects.requireNonNull(highest, "highest");
        return this;
    }

    private List<Rarity> rarities() {
        return List.of(RARITIES).subList(0, highest.ordinal() + 1);
    }

    /** What {@link #register} made. */
    public record Built(List<RuneItem> pieces, List<CraftingRecipe> recipes) {}

    /**
     * Registers the pieces and their recipes: 20 and 20 for a full line (4 from materials, 16 Upgrades), fewer when
     * {@link #upTo} stops early (Gale: 12 and 12). Fails at once, and registers
     * nothing, when the table is incomplete.
     */
    public Built register(ItemRegistry items, RecipeBook book, RuneConfig config) {
        validate();
        Map<String, RuneItem> pieces = new LinkedHashMap<>();
        for (Rarity rarity : rarities()) {
            for (ArmorKind kind : ArmorKind.values()) {
                pieces.put(pieceId(line, rarity, kind), piece(rarity, kind, config));
            }
        }
        List<RuneItem> registered = new ArrayList<>();
        pieces.values().forEach(piece -> registered.add(items.register(piece)));
        List<CraftingRecipe> recipes = new ArrayList<>();
        for (Rarity rarity : rarities()) {
            for (ArmorKind kind : ArmorKind.values()) {
                recipes.add(book.register(recipe(rarity, kind)));
            }
        }
        return new Built(List.copyOf(registered), List.copyOf(recipes));
    }

    private void validate() {
        for (ArmorKind kind : ArmorKind.values()) {
            if (!traitEffects.containsKey(kind)) {
                throw new IllegalStateException("Armor line '" + line + "' has no Trait for " + kind.id());
            }
        }
        for (Rarity rarity : rarities()) {
            if (!materials.containsKey(rarity)) {
                throw new IllegalStateException("Armor line '" + line + "' has no materials for " + rarity.id());
            }
            if (!levels.containsKey(rarity)) {
                throw new IllegalStateException("Armor line '" + line + "' has no Job Level for " + rarity.id());
            }
        }
    }

    private RuneItem piece(Rarity rarity, ArmorKind kind, RuneConfig config) {
        String traitId = traitId(line, kind);
        double value = config.traitNumber(traitId, rarity.id());
        ArmorSpec spec = ArmorSpec.of(kind)
                .withTrait(traitId, 0, TraitBinding.always(traitEffects.get(kind), value))
                .described("value", value);
        int[] defense = defenses.get(kind);
        if (defense != null) {
            spec = new ArmorSpec(
                    kind,
                    defense[rarity.ordinal()],
                    spec.toughness(),
                    spec.durability(),
                    spec.slots(),
                    spec.capacity(),
                    spec.trait(),
                    spec.traitBindings(),
                    spec.capacityModifier(),
                    spec.traitValues(),
                    spec.equipment());
        }
        return RuneItem.armor(pieceId(line, rarity, kind), rarity, model.apply(kind, rarity), spec);
    }

    private CraftingRecipe recipe(Rarity rarity, ArmorKind kind) {
        String id = pieceId(line, rarity, kind);
        Map<Character, Ingredient> ingredients = new LinkedHashMap<>();
        ingredients.put('M', materials.get(rarity));
        List<String> shape = BASE_SHAPES.get(kind);
        if (rarity != Rarity.COMMON) {
            // The Upgrade: the same piece one Rarity below is consumed, its Runes carry over.
            shape = UPGRADE_SHAPES.get(kind);
            ingredients.put('P', Ingredient.rune(pieceId(line, RARITIES[rarity.ordinal() - 1], kind)));
        }
        List<Ingredient> rare = rareMaterials.getOrDefault(rarity, List.of());
        if (!rare.isEmpty()) {
            shape = new ArrayList<>(shape);
            for (int i = 0; i < rare.size(); i++) {
                char symbol = (char) ('R' + i); // R, S, T
                replaceLastMaterial(shape, symbol);
                ingredients.put(symbol, rare.get(i));
            }
        }
        return new CraftingRecipe(id, job, levels.get(rarity), id, 1, shape, ingredients);
    }

    /** Puts {@code symbol} in the last {@code M} cell of the shape (rows are replaced in the list). */
    private static void replaceLastMaterial(List<String> shape, char symbol) {
        for (int row = shape.size() - 1; row >= 0; row--) {
            int col = shape.get(row).lastIndexOf('M');
            if (col >= 0) {
                char[] cells = shape.get(row).toCharArray();
                cells[col] = symbol;
                shape.set(row, new String(cells));
                return;
            }
        }
        throw new IllegalStateException("No material cell left in " + shape);
    }
}

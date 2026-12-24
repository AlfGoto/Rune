package com.alfgoto.rune.gameplay.items;

import com.alfgoto.rune.foundations.registry.Identified;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.text.Text;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jspecify.annotations.Nullable;

/**
 * The base of every custom item (ADR 0002): an id, a Rarity, a vanilla material and a model.
 * Each item type adds what is specific to it later (slots, Rank…).
 *
 * <p>{@code model} is the name of an item definition of the resource pack, in the {@code rune}
 * namespace (e.g. {@code test_rune} for {@code assets/rune/items/test_rune.json}), or a vanilla one written in full
 * ({@code minecraft:trident}: the item keeps the vanilla look).
 *
 * <p>{@code tool} is set for a Rune Tool (see {@link #tool(String, Rarity, ToolKind, String, ToolSpec)}),
 * and {@code null} for any other item.
 */
public record RuneItem(
        String id,
        Rarity rarity,
        Material material,
        String model,
        @Nullable ToolSpec tool,
        @Nullable ArmorSpec armor)
        implements Identified {

    public RuneItem {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(rarity, "rarity");
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(model, "model");
        if (id.isBlank() || !id.equals(id.toLowerCase(Locale.ROOT)) || id.contains(" ")) {
            throw new IllegalArgumentException("Item id must be lower case with no spaces: '" + id + "'");
        }
        if ((tool != null || armor != null) && rarity.isCursed()) {
            throw new IllegalArgumentException("Gear is never Cursed: " + id);
        }
        if (tool != null && ToolKind.of(material).isEmpty()) {
            throw new IllegalArgumentException("A Rune Tool must use a vanilla wooden tool as base: " + material);
        }
        if (armor != null && tool != null) {
            throw new IllegalArgumentException("An item cannot be both a Rune Tool and Rune Armor: " + id);
        }
        if (armor != null && ArmorKind.of(material).isEmpty()) {
            throw new IllegalArgumentException("Rune Armor must use a vanilla leather piece as base: " + material);
        }
    }

    /** A plain item (no tool stats). */
    public RuneItem(String id, Rarity rarity, Material material, String model) {
        this(id, rarity, material, model, null, null);
    }

    /** An item with optional Rune Tool data. */
    public RuneItem(String id, Rarity rarity, Material material, String model, @Nullable ToolSpec tool) {
        this(id, rarity, material, model, tool, null);
    }

    /** A Rune Tool of {@code kind}. */
    public static RuneItem tool(String id, Rarity rarity, ToolKind kind, String model, ToolSpec spec) {
        return new RuneItem(id, rarity, kind.material(), model, Objects.requireNonNull(spec, "spec").withKind(kind));
    }

    /** A Rune Armor piece (its kind is in {@code spec}). */
    public static RuneItem armor(String id, Rarity rarity, String model, ArmorSpec spec) {
        Objects.requireNonNull(spec, "spec");
        return new RuneItem(id, rarity, spec.kind().material(), model, null, spec);
    }

    /** The Rune Armor data, or empty when this item is not Rune Armor. */
    public Optional<ArmorSpec> armorSpec() {
        return Optional.ofNullable(armor);
    }

    /** The Rune Tool data, or empty when this item is not a Rune Tool. */
    public Optional<ToolSpec> toolSpec() {
        return Optional.ofNullable(tool);
    }

    /** The item model a stack is given ({@link #model}). */
    public NamespacedKey modelKey() {
        String vanilla = NamespacedKey.MINECRAFT + ":";
        return model.startsWith(vanilla)
                ? NamespacedKey.minecraft(model.substring(vanilla.length()))
                : new NamespacedKey(Text.NAMESPACE, model);
    }

    /** Translation key of the item name, e.g. {@code rune.item.flint_pickaxe}. */
    public String translationKey() {
        return Text.key("item", id);
    }

    /** English fallback from the id: {@code flint_pickaxe} becomes {@code Flint Pickaxe}. */
    public String fallbackName() {
        StringBuilder name = new StringBuilder();
        for (String word : id.split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!name.isEmpty()) {
                name.append(' ');
            }
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }
}

package com.alfgoto.rune.visuals.itemrendering;

import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ArmorStats;
import com.alfgoto.rune.gameplay.items.ItemRedrawer;
import com.alfgoto.rune.gameplay.items.MasteryStatus;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Text;
import com.alfgoto.rune.visuals.lore.LoreLines;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.ItemStack;

/**
 * Builds the name and lore of a Rune item from its data: the name in its Rarity colour, then the
 * Rarity line, then its stats. A Rune shows its Rank, Capacity Cost and where it fits; a Rune Tool
 * shows its Harvest Tier, slots, Capacity and Trait; any other item shows a placeholder until it
 * gets stats.
 */
public final class ItemRenderer implements ItemRedrawer {

    private final RuneRegistry runes;
    private final Function<RuneItem, Optional<ToolStats>> toolStats;
    private final Function<ItemStack, Optional<MasteryStatus>> mastery;
    private Function<RuneItem, Optional<ArmorStats>> armorStats = item -> Optional.empty();
    private Function<ItemStack, Optional<String>> blueprintId = stack -> Optional.empty();

    private java.util.function.BiPredicate<org.bukkit.inventory.meta.ItemMeta, RuneItem> isBroken =
            ItemRenderer::isBrokenGear;

    /** Replaces how a Broken piece is detected (tests: the mock server has no max durability). */
    ItemRenderer withBrokenCheck(java.util.function.BiPredicate<org.bukkit.inventory.meta.ItemMeta, RuneItem> check) {
        this.isBroken = check;
        return this;
    }

    /** {@code armorStats} gives the final stats of a Rune Armor piece (empty for other items). */
    public ItemRenderer withArmor(Function<RuneItem, Optional<ArmorStats>> armorStats) {
        this.armorStats = armorStats;
        return this;
    }

    /** {@code toolStats} gives the final stats of a Rune Tool (empty for other items). No Mastery shown. */
    public ItemRenderer(RuneRegistry runes, Function<RuneItem, Optional<ToolStats>> toolStats) {
        this(runes, toolStats, stack -> Optional.empty());
    }

    /** {@code mastery} gives the Mastery of a stack (empty when its tool has none). */
    public ItemRenderer(
            RuneRegistry runes,
            Function<RuneItem, Optional<ToolStats>> toolStats,
            Function<ItemStack, Optional<MasteryStatus>> mastery) {
        this.runes = runes;
        this.toolStats = toolStats;
        this.mastery = mastery;
    }

    /** {@code blueprintId} gives the Blueprint id of a Blueprint stack (empty for other items). */
    public ItemRenderer withBlueprints(Function<ItemStack, Optional<String>> blueprintId) {
        this.blueprintId = blueprintId;
        return this;
    }

    @Override
    public void redraw(ItemStack stack, RuneItem item) {
        String blueprint = blueprintId.apply(stack).orElse(null);
        if (blueprint != null) {
            drawBlueprint(stack, item, blueprint);
            return;
        }
        stack.editMeta(meta -> {
            meta.itemName(Text.translatable(item.translationKey(), item.fallbackName())
                    .color(item.rarity().color())
                    .decoration(TextDecoration.ITALIC, false));
            List<Component> lore = runes.find(item.id())
                    .map(rune -> runeLore(rune, runes.rankOf(stack)))
                    .orElseGet(() -> armorStats.apply(item)
                            .map(armor -> armorLore(item, armor))
                            .orElseGet(() -> lore(item, toolStats.apply(item), mastery.apply(stack))));
            if (isBroken.test(meta, item)) {
                lore = new ArrayList<>(lore);
                lore.add(0, brokenLine());
            }
            meta.lore(lore);
        });
    }

    /** True for a Rune Tool or Rune Armor piece at 0 durability. */
    static boolean isBrokenGear(org.bukkit.inventory.meta.ItemMeta meta, RuneItem item) {
        return (item.toolSpec().isPresent() || item.armorSpec().isPresent())
                && meta instanceof org.bukkit.inventory.meta.Damageable d
                && d.hasMaxDamage()
                && d.getDamage() >= d.getMaxDamage();
    }

    /** The red "Broken" line, first line of a Broken tool or armor piece. */
    static Component brokenLine() {
        return line(Text.translatable("rune.item.lore.broken", "Broken").color(NamedTextColor.RED));
    }

    /** "Blueprint: <recipe>" in the Rarity colour, with the Rarity and what using it does. */
    private static void drawBlueprint(ItemStack stack, RuneItem item, String id) {
        Component recipe = Text.translatable(Text.key("blueprint", id), capitalise(id.replace('_', ' ')));
        stack.editMeta(meta -> {
            meta.itemName(Text.translatable("rune.item.blueprint_named", "Blueprint: %s", recipe)
                    .color(item.rarity().color())
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    Text.rarityLine(item.rarity()).decoration(TextDecoration.ITALIC, false),
                    line(Text.translatable("rune.item.lore.blueprint", "Unlocks the recipe: %s", recipe)
                            .color(NamedTextColor.GRAY)),
                    line(Text.translatable("rune.item.lore.blueprint_use", "Right-click to learn it")
                            .color(NamedTextColor.DARK_GRAY))));
        });
    }

    /** Rarity, protection, slots, Capacity and Trait of a Rune Armor piece. */
    static List<Component> armorLore(RuneItem item, ArmorStats s) {
        List<Component> lore = new ArrayList<>();
        lore.add(Text.rarityLine(item.rarity()).decoration(TextDecoration.ITALIC, false));
        lore.add(stat("rune.item.lore.defense", "Protection: %s", Component.text(s.defense())));
        if (s.toughness() > 0) {
            lore.add(stat("rune.item.lore.toughness", "Toughness: %s", Component.text(s.toughness())));
        }
        lore.add(stat("rune.item.lore.slots", "Rune slots: %s", Component.text(s.slots())));
        lore.add(stat("rune.item.lore.capacity", "Capacity: %s", Component.text(s.capacity())));
        s.trait().ifPresent(trait -> lore.addAll(traitLines(
                trait, item.armorSpec().map(ArmorSpec::traitValues).orElse(Map.of()))));
        return lore;
    }

    static List<Component> lore(RuneItem item, Optional<ToolStats> stats) {
        return lore(item, stats, Optional.empty());
    }

    static List<Component> lore(RuneItem item, Optional<ToolStats> stats, Optional<MasteryStatus> mastery) {
        List<Component> lore = new ArrayList<>();
        lore.add(Text.rarityLine(item.rarity()).decoration(TextDecoration.ITALIC, false));
        if (stats.isEmpty()) {
            lore.add(line(Text.translatable("rune.item.lore.stats_placeholder", "No stats yet")
                    .color(NamedTextColor.DARK_GRAY)));
            return lore;
        }
        ToolStats s = stats.get();
        lore.add(stat(
                "rune.item.lore.harvest_tier",
                "Harvest Tier: %s",
                Text.translatable(s.tier().translationKey(), capitalise(s.tier().id()))));
        lore.add(stat("rune.item.lore.slots", "Rune slots: %s", Component.text(s.slots())));
        lore.add(stat(
                "rune.item.lore.capacity",
                "Capacity: %s",
                Component.text(mastery.map(MasteryStatus::capacity).orElse(s.capacity()))));
        mastery.ifPresent(m -> {
            if (m.maxed()) {
                lore.add(stat("rune.item.lore.mastery_max", "Mastery: +%s Capacity (max)", Component.text(m.bonus())));
                return;
            }
            lore.add(stat(
                    "rune.item.lore.mastery",
                    "Mastery: +%s / +%s Capacity",
                    Component.text(m.bonus()),
                    Component.text(m.maxBonus())));
            lore.add(stat(
                    "rune.item.lore.mastery_next",
                    "Next +1 Capacity: %s / %s",
                    Component.text(m.towardsNext()),
                    Component.text(m.perCapacity())));
        });
        s.trait().ifPresent(trait -> lore.addAll(traitLines(
                trait, item.toolSpec().map(ToolSpec::traitValues).orElse(Map.of()))));
        return lore;
    }

    private static Component stat(String key, String fallback, Component... values) {
        Component[] white = new Component[values.length];
        for (int i = 0; i < values.length; i++) {
            white[i] = values[i].color(NamedTextColor.WHITE);
        }
        return line(Text.translatable(key, fallback, white).color(NamedTextColor.GRAY));
    }

    private static Component line(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }

    private static String capitalise(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private List<Component> runeLore(Rune rune, int rank) {
        List<Component> lore = new ArrayList<>();
        lore.add(Text.rarityLine(rune.rarity()).decoration(TextDecoration.ITALIC, false));
        List<Component> description = description(rune, rank);
        if (!description.isEmpty()) {
            lore.addAll(description);
            lore.add(Component.empty());
        }
        if (rune.isActive()) {
            lore.add(Text.translatable("rune.item.lore.active_use", "Right-click to use")
                    .color(NamedTextColor.GOLD)
                    .decoration(TextDecoration.ITALIC, false));
        }
        if (rune.maxRank().isPresent() && rank >= rune.maxRank().getAsInt()) {
            lore.add(Text.translatable("rune.item.lore.max_rank", "Max Rank")
                    .color(NamedTextColor.GOLD)
                    .decoration(TextDecoration.ITALIC, false));
        }
        lore.add(gray(Text.translatable(
                "rune.item.lore.capacity_cost", "Capacity Cost: %s", Component.text(runes.capacityCost(rune, rank)))));
        lore.addAll(fitsLines(rune));
        return lore;
    }

    /**
     * The Fits line, wrapped so it is never wider than {@link LoreLines#MAX_WIDTH}: "Fits: A, B," then the
     * next names on the following lines.
     */
    private static List<Component> fitsLines(Rune rune) {
        Map<String, Fit> byKey = new LinkedHashMap<>();
        for (Fit fit : rune.fits()) {
            byKey.put(fit.translationKey(), fit);
        }
        List<List<String>> lines = LoreLines.wrapList("rune.item.lore.fits", new ArrayList<>(byKey.keySet()));
        List<Component> out = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            List<Component> names = new ArrayList<>();
            for (String key : lines.get(i)) {
                names.add(Text.translatable(key, byKey.get(key).englishName()));
            }
            // Plain ", " (commas(true) would add an English "and"); matches the width LoreLines measures.
            Component joined = Component.join(JoinConfiguration.separator(Component.text(", ")), names);
            if (i < lines.size() - 1) {
                joined = joined.append(Component.text(","));
            }
            out.add(gray(i == 0 ? Text.translatable("rune.item.lore.fits", "Fits: %s", joined) : joined));
        }
        return out;
    }

    /**
     * The description of a Rune at {@code rank}: its template lines with the values in white. Empty if the Rune
     * has no description key, or if the template uses a value the Rune does not provide (logged at startup).
     */
    private static List<Component> description(Rune rune, int rank) {
        return describe(rune.descriptionKey(rank), rune.descriptionValues(rank), rune.descriptionTarget().orElse(null));
    }

    /** The lines of the description template {@code key} filled with {@code values}; empty if it cannot be. */
    private static List<Component> describe(String key, Map<String, Double> values) {
        return describe(key, values, null);
    }

    /** Same, and {@code {target}} (if any) is the translation of {@code targetKey}. */
    private static List<Component> describe(
            String key, Map<String, Double> values, @org.jspecify.annotations.Nullable String targetKey) {
        Optional<LoreLines.Wrapped> found = LoreLines.find(key);
        if (found.isEmpty()) {
            return List.of();
        }
        LoreLines.Wrapped wrapped = found.get();
        List<Component> args = new ArrayList<>();
        for (String name : wrapped.placeholders()) {
            if (name.equals("target") && targetKey != null) {
                args.add(Component.translatable(targetKey).color(NamedTextColor.WHITE));
                continue;
            }
            Double value = values.get(name);
            if (value == null) {
                return List.of();
            }
            args.add(Component.text(LoreLines.number(value)).color(NamedTextColor.WHITE));
        }
        return wrappedLines(wrapped, args);
    }

    private static List<Component> wrappedLines(LoreLines.Wrapped wrapped, List<Component> args) {
        List<Component> out = new ArrayList<>();
        for (int i = 0; i < wrapped.count(); i++) {
            out.add(gray(Text.translatable(wrapped.partKey(i), wrapped.english(i), args.toArray(new Component[0]))));
        }
        return out;
    }

    /**
     * The Trait line of a tool or armor piece, wrapped (one single line if it has no wrapped text), then the
     * Trait description ({@code rune.trait.<id>.desc}) filled with {@code values}, right under it.
     */
    private static List<Component> traitLines(String trait, Map<String, Double> values) {
        List<Component> lines = new ArrayList<>();
        Optional<LoreLines.Wrapped> found = LoreLines.find("rune.item.lore.trait." + trait);
        if (found.isPresent()) {
            lines.addAll(wrappedLines(found.get(), List.of()));
        } else {
            lines.add(stat(
                    "rune.item.lore.trait",
                    "Trait: %s",
                    Text.translatable(Text.key("trait", trait), capitalise(trait.replace('_', ' ')))));
        }
        lines.addAll(describe("rune.trait." + trait + ".desc", values));
        return lines;
    }

    private static Component gray(Component component) {
        return component.color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
    }
}

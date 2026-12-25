package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ArmorStats;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.MasteryStatus;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * The Loadout of a Rune Tool or a Rune Armor piece: which Runes are installed, the Capacity check and
 * the effect totals. In the method names, "tool" means either one.
 *
 * <p>The installed Runes are stored on the item's PersistentDataContainer under {@code rune:loadout}, as
 * {@code id:rank;id:rank}, so they travel with it. Slots are the positions in that list, from 1;
 * uninstalling a Rune moves the next ones up. Installing and uninstalling are free and possible anytime.
 *
 * <p>Capacity is the base Capacity ({@link ToolStats#capacity()} or {@link ArmorStats#capacity()}).
 * It already includes the Trait's Capacity modifier. A Rune Tool adds its Mastery Capacity
 * ({@link ToolMastery}) when the Loadout is built with one.
 *
 * <p>Rune Armor takes only the Runes whose Fits name its piece ({@link Fit#HELMET}…). A Player Rune
 * ({@link Fit#PLAYER}) never goes in armor.
 */
public final class ToolLoadout {

    /** One installed Rune with its Rank. */
    public record Installed(Rune rune, int rank) {}

    /** The result of {@link #install}. */
    public enum Result {
        INSTALLED,
        /** The stack is not a Rune Tool or Rune Armor. */
        NOT_A_TOOL,
        /** The Rune cannot go in this kind of tool or armor piece. */
        DOES_NOT_FIT,
        /** The Rank is not allowed by the Rune's Max Rank (or is below 1). */
        BAD_RANK,
        /** Every Rune slot of the tool is used. */
        NO_FREE_SLOT,
        /** The Capacity Cost would go over the tool's Capacity. */
        OVER_CAPACITY,
        /** This Rune is already installed here, at any Rank: a Loadout holds one copy of each Rune. */
        ALREADY_INSTALLED
    }

    private final ItemRegistry items;
    private final RuneRegistry runes;
    private final NamespacedKey loadoutKey;
    private final @Nullable ToolMastery mastery;
    private final LoadoutGuards guards;

    public ToolLoadout(Plugin plugin, ItemRegistry items, RuneRegistry runes) {
        this(plugin, items, runes, null);
    }

    public ToolLoadout(Plugin plugin, ItemRegistry items, RuneRegistry runes, @Nullable ToolMastery mastery) {
        this(plugin, items, runes, mastery, new LoadoutGuards());
    }

    public ToolLoadout(
            Plugin plugin,
            ItemRegistry items,
            RuneRegistry runes,
            @Nullable ToolMastery mastery,
            LoadoutGuards guards) {
        this.guards = guards;
        this.mastery = mastery;
        this.items = items;
        this.runes = runes;
        this.loadoutKey = new NamespacedKey(plugin, "loadout");
    }

    /**
     * The {@link Fit}s a kind of tool accepts. A sword and a dagger take the sword-like Fit; an axe takes its own
     * Fit and the sword-like one (a Rune that fits one weapon of a family fits all of them).
     */
    public static Set<Fit> fitsOf(ToolKind kind) {
        return switch (kind) {
            case PICKAXE -> Set.of(Fit.PICKAXE);
            case AXE -> Set.of(Fit.AXE, Fit.SWORD_LIKE);
            case SHOVEL -> Set.of(Fit.SHOVEL);
            case HOE -> Set.of(Fit.HOE);
            case SWORD, DAGGER, TRIDENT -> Set.of(Fit.SWORD_LIKE);
            case BOW, CROSSBOW -> Set.of(Fit.BOW_LIKE);
            case WAND -> Set.of(Fit.BOW_LIKE, Fit.WAND);
            case FISHING_ROD -> Set.of(Fit.FISHING_ROD);
        };
    }

    /** The {@link Fit} of a kind of armor piece. */
    public static Fit fitOf(ArmorKind kind) {
        return switch (kind) {
            case HELMET -> Fit.HELMET;
            case CHESTPLATE -> Fit.CHESTPLATE;
            case LEGGINGS -> Fit.LEGGINGS;
            case BOOTS -> Fit.BOOTS;
        };
    }

    /** The final stats of {@code tool} if it is a Rune Tool. */
    public Optional<ToolStats> stats(ItemStack tool) {
        return items.of(tool).flatMap(items::toolStats);
    }

    /** The final stats of {@code armor} if it is a Rune Armor piece. */
    public Optional<ArmorStats> armorStats(ItemStack armor) {
        return items.of(armor).flatMap(items::armorStats);
    }

    /** What a Loadout allows on one item: slots, Capacity and which Runes fit. */
    private record Limits(int slots, int capacity, Predicate<Rune> fits) {}

    private Optional<Limits> limits(ItemStack stack) {
        Optional<ToolStats> tool = stats(stack);
        if (tool.isPresent()) {
            ToolStats s = tool.get();
            Set<Fit> toolFits = fitsOf(s.kind());
            int capacity = mastery == null
                    ? s.capacity()
                    : mastery.status(stack).map(MasteryStatus::capacity).orElse(s.capacity());
            return Optional.of(new Limits(s.slots(), capacity, rune -> !Collections.disjoint(rune.fits(), toolFits)));
        }
        return armorStats(stack).map(s -> {
            Fit fit = fitOf(s.kind());
            return new Limits(
                    s.slots(),
                    s.capacity(),
                    rune -> rune.fits().contains(fit));
        });
    }

    /** Whether {@code stack} is a Rune Tool or a Rune Armor piece (it has a Loadout). */
    public boolean isGear(ItemStack stack) {
        return stack != null && limits(stack).isPresent();
    }

    /** The number of Rune slots of the tool or armor piece, or 0 if it is neither. */
    public int slots(ItemStack tool) {
        return limits(tool).map(Limits::slots).orElse(0);
    }

    /** Whether {@code rune} can go in this tool or armor piece (its kind), ignoring slots and Capacity. */
    public boolean fits(ItemStack tool, Rune rune) {
        return limits(tool).map(l -> l.fits().test(rune)).orElse(false);
    }

    /** The installed Runes, in slot order. Empty for anything that is not a Rune Tool or Rune Armor. */
    public List<Installed> installed(ItemStack tool) {
        List<Installed> list = new ArrayList<>();
        if (limits(tool).isEmpty()) {
            return list;
        }
        String raw = tool.getItemMeta().getPersistentDataContainer().get(loadoutKey, PersistentDataType.STRING);
        if (raw == null || raw.isEmpty()) {
            return list;
        }
        for (String entry : raw.split(";")) {
            int colon = entry.lastIndexOf(':');
            if (colon < 1) {
                continue;
            }
            Optional<Rune> rune = runes.find(entry.substring(0, colon));
            if (rune.isEmpty()) {
                continue; // a Rune that no longer exists
            }
            try {
                list.add(new Installed(rune.get(), Math.max(1, Integer.parseInt(entry.substring(colon + 1)))));
            } catch (NumberFormatException e) {
                // a damaged entry is skipped
            }
        }
        return list;
    }

    /** Whether {@code list} already holds {@code rune}, whatever its Rank (CONTEXT.md, One copy per Loadout). */
    static boolean hasRune(List<Installed> list, Rune rune) {
        return list.stream().anyMatch(i -> i.rune().id().equals(rune.id()));
    }

    /** The Capacity used by the installed Runes. */
    public long used(ItemStack tool) {
        long sum = 0;
        for (Installed installed : installed(tool)) {
            sum += runes.capacityCost(installed.rune(), installed.rank());
        }
        return sum;
    }

    /** The Capacity of the tool or armor piece, or 0 if it is neither. */
    public int capacity(ItemStack tool) {
        return limits(tool).map(Limits::capacity).orElse(0);
    }

    /** Installs {@code rune} at {@code rank} on {@code tool}. The item is changed only when it succeeds. */
    public Result install(ItemStack tool, Rune rune, int rank) {
        Optional<Limits> limits = limits(tool);
        if (limits.isEmpty()) {
            return Result.NOT_A_TOOL;
        }
        if (!limits.get().fits().test(rune)) {
            return Result.DOES_NOT_FIT;
        }
        if (!rune.allowsRank(rank)) {
            return Result.BAD_RANK;
        }
        List<Installed> list = installed(tool);
        if (hasRune(list, rune)) {
            return Result.ALREADY_INSTALLED;
        }
        if (list.size() >= limits.get().slots()) {
            return Result.NO_FREE_SLOT;
        }
        if (used(tool) + runes.capacityCost(rune, rank) > limits.get().capacity()) {
            return Result.OVER_CAPACITY;
        }
        list.add(new Installed(rune, rank));
        write(tool, list);
        Bukkit.getPluginManager().callEvent(new LoadoutChangeEvent(new LoadoutChange(null, tool, rune, 0, rank)));
        return Result.INSTALLED;
    }

    /**
     * Removes the Rune in {@code slot} (from 1) and returns it, or empty if the slot is empty, the stack is
     * not a Rune Tool, or a {@link LoadoutGuard} refuses.
     */
    public Optional<Installed> uninstall(ItemStack tool, int slot) {
        return tryUninstall(tool, slot).removed();
    }

    /** Like {@link #uninstall}, and says why when a {@link LoadoutGuard} refuses. */
    public LoadoutRemoval tryUninstall(ItemStack tool, int slot) {
        List<Installed> list = installed(tool);
        if (slot < 1 || slot > list.size()) {
            return LoadoutRemoval.empty();
        }
        Installed target = list.get(slot - 1);
        LoadoutChange change = new LoadoutChange(null, tool, target.rune(), target.rank(), 0);
        Optional<Component> refusal = guards.refusal(change);
        if (refusal.isPresent()) {
            return LoadoutRemoval.refused(refusal.get());
        }
        list.remove(slot - 1);
        write(tool, list);
        Bukkit.getPluginManager().callEvent(new LoadoutChangeEvent(change));
        return LoadoutRemoval.of(target);
    }

    /**
     * Carries the Runes of {@code sources} over to {@code result} (an Upgrade): each Rune is installed in order
     * (sources in the given order, slots in order) if it still fits, and the Runes that do not fit are returned
     * so the caller can give them back. Sources that are not Rune Tools are ignored.
     */
    public List<Installed> inherit(ItemStack result, List<ItemStack> sources) {
        return upgrade(result, sources).overflow();
    }

    /**
     * The Runes of an Upgrade that did not fit ({@code overflow}), and the message of a {@link LoadoutGuard}
     * when one of them may not leave its item: the craft must then be refused.
     */
    public record Upgrade(List<Installed> overflow, Optional<Component> refusal) {}

    /**
     * Like {@link #inherit}, and says when the Upgrade must be refused. The Runes a guard holds on their item (a
     * locked Cursed Rune) are installed first, so the free ones are given back instead.
     */
    public Upgrade upgrade(ItemStack result, List<ItemStack> sources) {
        List<Installed> overflow = new ArrayList<>();
        Optional<Component> refused = Optional.empty();
        for (boolean heldPass : new boolean[] {true, false}) {
            for (ItemStack source : sources) {
                for (Installed old : installed(source)) {
                    Optional<Component> hold =
                            guards.refusal(new LoadoutChange(null, source, old.rune(), old.rank(), 0));
                    if (hold.isPresent() != heldPass) {
                        continue;
                    }
                    if (install(result, old.rune(), old.rank()) == Result.INSTALLED) {
                        guards.carry(source, result, old.rune());
                    } else {
                        overflow.add(old);
                        refused = refused.or(() -> hold);
                    }
                }
            }
        }
        return new Upgrade(overflow, refused);
    }

    /** What {@link #tryUninstall} would answer for {@code slot} (from 1), without removing anything. */
    public Optional<Component> refusal(ItemStack tool, int slot) {
        List<Installed> list = installed(tool);
        if (slot < 1 || slot > list.size()) {
            return Optional.empty();
        }
        Installed target = list.get(slot - 1);
        return guards.refusal(new LoadoutChange(null, tool, target.rune(), target.rank(), 0));
    }

    /** The Trait bindings of {@code tool} (a Rune Tool or Rune Armor), empty for anything else. */
    public List<TraitBinding> traitBindings(ItemStack tool) {
        Optional<RuneItem> item = items.of(tool);
        if (item.isEmpty()) {
            return List.of();
        }
        if (item.get().toolSpec().isPresent()) {
            return item.get().toolSpec().get().traitBindings();
        }
        return item.get().armorSpec().map(ArmorSpec::traitBindings).orElse(List.of());
    }

    /** The sources of the Runes installed in {@code tool} (no Trait bindings). */
    public List<Stacking.Source> installedSources(ItemStack tool) {
        List<Stacking.Source> sources = new ArrayList<>();
        for (Installed installed : installed(tool)) {
            sources.add(new Stacking.Source(installed.rune().effect(), installed.rank()));
        }
        return sources;
    }

    /**
     * Every effect source of {@code tool}, ready for {@link Stacking}: first its Trait bindings (value x scale),
     * then the installed Runes. This is what feeds the Effect system. A Scale that needs a player gives 0 here;
     * use {@link #sources(ItemStack, Player)} when a player is at hand.
     */
    public List<Stacking.Source> sources(ItemStack tool) {
        return sources(tool, null);
    }

    /** Same as {@link #sources(ItemStack)}, with the player the Scales are read for. */
    public List<Stacking.Source> sources(ItemStack tool, @Nullable Player player) {
        List<Stacking.Source> sources = new ArrayList<>();
        for (TraitBinding binding : traitBindings(tool)) {
            sources.add(binding.source(player, tool));
        }
        for (Installed installed : installed(tool)) {
            sources.add(new Stacking.Source(installed.rune().effect(), installed.rank()));
        }
        return sources;
    }

    /**
     * The Trait sources of the armor pieces in {@code worn} (installed Runes are not counted). They count towards
     * the player's totals for the effects that read the player.
     */
    public List<Stacking.Source> wornSources(Iterable<ItemStack> worn, @Nullable Player player) {
        List<Stacking.Source> sources = new ArrayList<>();
        for (ItemStack piece : worn) {
            if (piece == null || armorStats(piece).isEmpty()) {
                continue;
            }
            for (TraitBinding binding : traitBindings(piece)) {
                sources.add(binding.source(player, piece));
            }
        }
        return sources;
    }

    /** The Trait sources of the armor {@code player} wears. */
    public List<Stacking.Source> wornSources(Player player) {
        return wornSources(Arrays.asList(player.getInventory().getArmorContents()), player);
    }

    /** The stacked value of {@code effectId} from the armor {@code player} wears. */
    public double wornTotal(Player player, String effectId) {
        return Stacking.total(effectId, wornSources(player));
    }

    /** The stacked value of the effect {@code effectId} on {@code tool} (see {@link Stacking#total}). */
    public double total(ItemStack tool, String effectId) {
        return Stacking.total(effectId, sources(tool));
    }

    private void write(ItemStack tool, List<Installed> list) {
        StringBuilder raw = new StringBuilder();
        for (Installed installed : list) {
            if (!raw.isEmpty()) {
                raw.append(';');
            }
            raw.append(installed.rune().id()).append(':').append(installed.rank());
        }
        String value = raw.toString();
        items.update(tool, meta -> {
            if (value.isEmpty()) {
                meta.getPersistentDataContainer().remove(loadoutKey);
            } else {
                meta.getPersistentDataContainer().set(loadoutKey, PersistentDataType.STRING, value);
            }
        });
    }
}

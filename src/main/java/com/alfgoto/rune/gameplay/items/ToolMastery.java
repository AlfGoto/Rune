package com.alfgoto.rune.gameplay.items;

import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.config.ToolConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Mastery (docs/jobs/mining.md, woodcutting.md, combat-archery.md, fishing/rod-mastery.md): a Rune Tool gains +1
 * Capacity every N valuable Job Actions, up to a share of its base Capacity. The count is kept on the stack in its
 * PDC under {@code rune:mastery}, so it travels with the tool. Pickaxes count ores, axes count logs, hoes
 * count crops, shovels count natural blocks dug, weapons count kills, fishing rods count catches.
 */
public final class ToolMastery {

    private final ItemRegistry items;
    private final ToolConfig config;
    private final NamespacedKey key;
    /** Tools with their own Mastery rule (they count other blocks than their kind), by item id. */
    private final Map<String, Own> own = new HashMap<>();

    /** Weapons that are out of the inventory (a thrown trident): they count their own kills. */
    private final List<AwayWeapons> away = new ArrayList<>();

    /** Counts a kill on a weapon that is not in the inventory right now; false when {@code weapon} is not one of them. */
    public interface AwayWeapons {
        boolean addKill(UUID owner, ItemStack weapon, double share);
    }

    /** A tool's own Mastery: the blocks it counts and the actions for +1 Capacity. */
    private record Own(int actionsPerCapacity, Predicate<Material> counts) {}

    public ToolMastery(Plugin plugin, ItemRegistry items, ToolConfig config) {
        this.items = items;
        this.config = config;
        this.key = new NamespacedKey(plugin, "mastery");
    }

    /**
     * Gives the tool {@code itemId} its own Mastery: it counts the blocks {@code counts} accepts, weighted like a crop
     * Harvest, every {@code actionsPerCapacity} of them, instead of its kind's rule (the Gourd Cleaver is an axe that
     * counts pumpkins and melons).
     */
    public void registerOwn(String itemId, int actionsPerCapacity, Predicate<Material> counts) {
        own.put(itemId, new Own(actionsPerCapacity, counts));
    }

    /** Whether {@code item} has its own Mastery rule (see {@link #registerOwn}). */
    public boolean hasOwn(RuneItem item) {
        return own.containsKey(item.id());
    }

    /** Whether breaking {@code block} is a valuable Job Action for {@code item}: its own rule first. */
    public boolean counts(RuneItem item, ToolKind kind, Material block) {
        Own rule = own.get(item.id());
        return rule != null ? rule.counts().test(block) : counts(kind, block);
    }

    /** Actions needed for +1 Capacity on {@code item}: its own rule first, else its kind's. */
    public int actionsPerCapacity(RuneItem item, ToolKind kind) {
        Own rule = own.get(item.id());
        return rule != null ? rule.actionsPerCapacity() : actionsPerCapacity(kind);
    }

    /** Actions needed for +1 Capacity on this kind of tool, or 0 when the kind has no Mastery. */
    public int actionsPerCapacity(ToolKind kind) {
        return switch (kind) {
            case PICKAXE -> config.pickaxeMasteryActions();
            case AXE -> config.axeMasteryActions();
            case HOE -> config.hoeMasteryActions();
            case SHOVEL -> config.shovelMasteryActions();
            case SWORD, DAGGER, TRIDENT, BOW, CROSSBOW, WAND -> config.weaponMasteryKills();
            case FISHING_ROD -> config.rodMasteryCatches();
        };
    }

    /** Whether breaking {@code block} is a valuable Job Action for a tool of {@code kind}. */
    public static boolean counts(ToolKind kind, Material block) {
        return switch (kind) {
            case PICKAXE -> isOre(block);
            case AXE -> isLog(block);
            case HOE -> FarmingCrops.isCrop(block);
            // Suspicious sand and gravel give 0 XP when broken (docs/jobs/excavation.md), so 0 Mastery too.
            case SHOVEL -> Tag.MINEABLE_SHOVEL.isTagged(block)
                    && block != Material.SUSPICIOUS_SAND
                    && block != Material.SUSPICIOUS_GRAVEL;
            case SWORD, DAGGER, TRIDENT, BOW, CROSSBOW, WAND, FISHING_ROD -> false;
        };
    }

    /** Ores: the vanilla ore tags, nether gold, nether quartz and ancient debris. */
    static boolean isOre(Material block) {
        return Tag.COAL_ORES.isTagged(block)
                || Tag.COPPER_ORES.isTagged(block)
                || Tag.DIAMOND_ORES.isTagged(block)
                || Tag.EMERALD_ORES.isTagged(block)
                || Tag.GOLD_ORES.isTagged(block)
                || Tag.IRON_ORES.isTagged(block)
                || Tag.LAPIS_ORES.isTagged(block)
                || Tag.REDSTONE_ORES.isTagged(block)
                || block == Material.NETHER_GOLD_ORE
                || block == Material.NETHER_QUARTZ_ORE
                || block == Material.ANCIENT_DEBRIS;
    }

    /** Logs: logs, wood, Nether stems, giant mushroom stems, chorus plants. Leaves do not count. */
    public static boolean isLog(Material block) {
        return Tag.LOGS.isTagged(block) || block == Material.MUSHROOM_STEM || block == Material.CHORUS_PLANT;
    }

    /** The Capacity Mastery has added at {@code progress}: floor(progress / perCapacity), capped. */
    public static int bonus(double progress, int perCapacity, int maxBonus) {
        if (perCapacity <= 0 || progress <= 0) {
            return 0;
        }
        return (int) Math.min(maxBonus, Math.floor(progress / perCapacity + 1e-9));
    }

    /** The most Capacity Mastery can add to a tool with this base Capacity (share of it, rounded down). */
    public int maxBonus(int baseCapacity) {
        return (int) Math.floor(baseCapacity * config.masteryMaxBonus() + 1e-9);
    }

    /** Mastery of {@code stack}, or empty when it is not a Rune Tool with Mastery. */
    public Optional<MasteryStatus> status(ItemStack stack) {
        Optional<RuneItem> item = items.of(stack);
        if (item.isEmpty()) {
            return Optional.empty();
        }
        return items.toolStats(item.get()).flatMap(stats -> {
            int per = actionsPerCapacity(item.get(), stats.kind());
            if (per <= 0) {
                return Optional.empty();
            }
            double progress = progress(stack);
            int max = maxBonus(stats.capacity());
            return Optional.of(new MasteryStatus(progress, per, stats.capacity(), bonus(progress, per, max), max));
        });
    }

    /** Adds weapons that may be away from the inventory when they kill. */
    public void addAwayWeapons(AwayWeapons weapons) {
        away.add(weapons);
    }

    /** Like {@link #addKill(PlayerInventory, ItemStack, double)}, after asking the weapons that are away. */
    public boolean addKill(Player player, ItemStack weapon, double share) {
        return away.stream().anyMatch(weapons -> weapons.addKill(player.getUniqueId(), weapon, share))
                || addKill(player.getInventory(), weapon, share);
    }

    /**
     * Counts a kill for the weapon that made it: {@code share} of a full kill (spawner and farm kills count less).
     * Only weapons ({@link ToolKind#isWeapon}). {@code weapon} may be a snapshot (an arrow, a Wither wound and a weapon
     * copy each keep a clone), so the count goes on the matching stack of {@code inventory}: the one with the same data,
     * else one with the same item id, the main hand first. None there = nothing is counted.
     */
    public boolean addKill(PlayerInventory inventory, ItemStack weapon, double share) {
        Optional<RuneItem> item = items.of(weapon);
        if (item.flatMap(items::toolStats).filter(stats -> stats.kind().isWeapon()).isEmpty()) {
            return false;
        }
        List<ItemStack> same = Stream.concat(
                        Stream.of(inventory.getItemInMainHand()), Arrays.stream(inventory.getContents()))
                .filter(stack -> items.of(stack).equals(item))
                .toList();
        ItemStack wanted = withoutUse(weapon);
        return same.stream()
                .filter(stack -> withoutUse(stack).isSimilar(wanted))
                .findFirst()
                .or(() -> same.stream().findFirst())
                .map(stack -> add(stack, share))
                .orElse(false);
    }

    /** A copy of {@code stack} without what changes with use (Mastery count, wear, lore), to compare two weapons. */
    private ItemStack withoutUse(ItemStack stack) {
        ItemStack copy = stack.clone();
        copy.editMeta(meta -> {
            meta.getPersistentDataContainer().remove(key);
            meta.lore(null);
            if (meta instanceof Damageable damageable) {
                damageable.setDamage(0);
            }
        });
        return copy;
    }

    /** Actions counted on {@code stack} (0 if none). */
    public double progress(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return 0;
        }
        Double value = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.DOUBLE);
        return value == null ? 0 : value;
    }

    /**
     * Counts {@code amount} more actions on {@code stack} and redraws its lore. Stops counting once
     * Mastery is maxed. Does nothing when the stack has no Mastery. Returns whether it counted.
     */
    public boolean add(ItemStack stack, double amount) {
        if (!(amount > 0)) {
            return false;
        }
        Optional<MasteryStatus> status = status(stack);
        if (status.isEmpty() || status.get().maxed()) {
            return false;
        }
        double next = status.get().progress() + amount;
        items.update(stack, meta -> meta.getPersistentDataContainer().set(key, PersistentDataType.DOUBLE, next));
        return true;
    }
}

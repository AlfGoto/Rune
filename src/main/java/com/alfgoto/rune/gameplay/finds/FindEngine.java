package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.triggers.BlockOrigin;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import com.alfgoto.rune.gameplay.drops.DropOwner;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.PluginManager;
import org.jetbrains.annotations.Nullable;

/**
 * The one Find engine (docs/history/rework-1.1.md, D10 to D13). Every source (a block, a Felled Tree, leaves, a Harvest)
 * rolls through {@link #roll}; nothing else rolls a Find. Rules, in one place:
 * <ul>
 *   <li>the chance is a stable hash of the position and the Find id ({@link FindRoll}), never a random number;</li>
 *   <li>a placed or fluid-made block gives no Find; a block grown with bone meal rolls at
 *       {@code finds.bonemeal-multiplier}; a crop that is not mature gives none;</li>
 *   <li>a block broken by an area effect or an Allay rolls at {@code finds.area-multiplier};</li>
 *   <li>a Find is only an item (no Cache roll); bonus Job XP is a per-Job setting ({@link FindSettings});</li>
 *   <li>the sound and the particle are Feedback's: the engine fires a {@link FindDroppedEvent}.</li>
 * </ul>
 */
public final class FindEngine {

    private final FindRegistry finds;
    private final ItemRegistry items;
    private final FindChance findChance;
    private final BlockTracker tracker;
    private final JobProgress progress;
    private final FindSettings settings;
    private final PluginManager events;

    public FindEngine(
            FindRegistry finds,
            ItemRegistry items,
            FindChance findChance,
            BlockTracker tracker,
            JobProgress progress,
            FindSettings settings,
            PluginManager events) {
        this.finds = finds;
        this.items = items;
        this.findChance = findChance;
        this.tracker = tracker;
        this.progress = progress;
        this.settings = settings;
        this.events = events;
    }

    public FindChance findChance() {
        return findChance;
    }

    /**
     * Rolls every Find of {@code source} that a block of {@code type} at {@code at} can drop, and drops the ones
     * that win.
     *
     * @param at the position (also gives the world and the biome)
     * @param type the block type: it can differ from the block now at {@code at} (a Felled Tree's last log)
     * @param origin how the block came to be
     * @param player who caused it; {@code null} for leaves that decay (no Find chance bonus, no XP)
     * @param tool the item in the player's main hand
     * @param areaBreak true when an area effect or an Allay broke it
     */
    public void roll(
            FindSource source,
            Block at,
            Material type,
            BlockOrigin origin,
            @Nullable Player player,
            @Nullable ItemStack tool,
            boolean areaBreak) {
        List<FindDef> candidates = finds.candidates(source, type, at.getBiome().getKey().getKey(), at.getY());
        if (candidates.isEmpty()) {
            return;
        }
        double factor = originFactor(at, type, origin);
        if (factor <= 0) {
            return; // placed, fluid-made or not mature: never a Find
        }
        double area = areaBreak ? settings.area() : 1;
        double multiplier = player == null ? 1 : findChance.multiplier(player);
        double triple = player == null ? 0 : findChance.tripleChance(player);
        boolean thundering = at.getWorld().isThundering();
        for (FindDef def : candidates) {
            if (def.thunderstorm() && !thundering) {
                continue; // e.g. Fulgurite: only in a thunderstorm
            }
            double chance = FindRoll.chance(def.chance(), multiplier, area * factor);
            if (FindRoll.drops(at.getWorld().getUID(), at.getX(), at.getY(), at.getZ(), def.id(), chance)) {
                // Telluric Spade: a chance that the Find drops as a stack of 3
                drop(at, def, Stacking.rolls(triple, Math::random) > 0 ? 3 : 1, player);
            }
        }
    }

    /**
     * True when digging this natural block now drops a {@link FindSource#BLOCK} Find, with this Find chance
     * multiplier and no Area rule (the Dowser's Shovel peeks: the roll is stable).
     */
    public boolean peek(Block block, double multiplier) {
        if (block.getType().isAir()) {
            return false;
        }
        List<FindDef> candidates =
                finds.candidates(block.getType(), block.getBiome().getKey().getKey(), block.getY());
        if (candidates.isEmpty()) {
            return false; // most blocks: no Block Tracking lookup
        }
        if (tracker.has(block, BlockTag.PLACED) || tracker.has(block, BlockTag.FLUID)) {
            return false;
        }
        boolean thundering = block.getWorld().isThundering();
        for (FindDef def : candidates) {
            if (def.thunderstorm() && !thundering) {
                continue;
            }
            double chance = FindRoll.chance(def.chance(), multiplier, 1);
            if (FindRoll.drops(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ(), def.id(), chance)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The chance factor of a block: 1 when it is natural (or a crop that grew naturally), the bone-meal multiplier
     * when it was grown with bone meal, 0 otherwise (placed, fluid-made, or a crop that is not mature).
     */
    private double originFactor(Block at, Material type, BlockOrigin origin) {
        if (FarmingCrops.AGE_CROPS.contains(type)
                && at.getType() == type
                && (!(at.getBlockData() instanceof Ageable crop) || crop.getAge() < crop.getMaximumAge())) {
            return 0;
        }
        if (origin.mayMultiply()) {
            return 1;
        }
        if (origin.tags().contains(BlockTag.PLACED) || origin.tags().contains(BlockTag.FLUID)) {
            return 0;
        }
        return origin.tags().contains(BlockTag.GROWN_BONEMEAL) ? settings.bonemeal() : 0;
    }

    private void drop(Block at, FindDef def, int amount, @Nullable Player player) {
        ItemStack stack = items.create(items.get(def.id()), amount);
        Location where = at.getLocation().add(0.5, 0.5, 0.5);
        DropOwner.drop(player, where, stack);
        if (player != null && def.job() != null) {
            double xp = items.find(def.id())
                    .map(item -> settings.bonusXp(def.job().id(), item.rarity()))
                    .orElse(0.0);
            if (xp > 0) {
                progress.addJobXp(player.getUniqueId(), def.job(), xp);
            }
        }
        events.callEvent(new FindDroppedEvent(def, where, amount, player));
    }
}

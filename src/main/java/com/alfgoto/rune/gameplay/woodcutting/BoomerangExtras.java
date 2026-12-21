package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Multishot on a thrown weapon (docs/jobs/combat-archery.md, "Multishot"): one extra copy per Multishot Rank. A tool
 * sends its copies at the blocks around the target, a sword-like weapon at the mobs around it. The count is
 * {@link Multishot#extra}; the copies are flown by {@link Boomerang}.
 */
public final class BoomerangExtras {

    /** One extra weapon copy: aimed at {@code aim}, or (no aim) fanned out {@code yawOffset} degrees from the look. */
    public record Copy<T>(@Nullable T aim, double yawOffset) {}

    private BoomerangExtras() {}

    /**
     * Up to {@code count} different blocks within {@code radius} of {@code target} that pass {@code breakable}: blocks
     * of the target's type first, then the nearest. The target itself is never one of them.
     */
    public static List<Block> blocksAround(Block target, int count, int radius, Predicate<Block> breakable) {
        if (count <= 0) {
            return List.of();
        }
        return Shapes.cube(radius, Integer.MAX_VALUE).stream()
                .filter(offset -> offset.distanceSquared() > 0)
                .sorted(Comparator.comparingInt(Shapes.Offset::distanceSquared))
                .map(offset -> target.getRelative(offset.x(), offset.y(), offset.z()))
                .filter(breakable)
                // Stable: the nearest stay first within each group.
                .sorted(Comparator.comparing(block -> block.getType() != target.getType()))
                .limit(count)
                .toList();
    }

    /**
     * True when an extra copy of {@code tool} may break {@code block}. Stricter than the aimed block, because nobody
     * aimed at it: natural, made for this kind of tool, breakable, no block that holds things (chest, spawner...) and
     * {@code harvestable} (the tool's Harvest Tier).
     */
    public static boolean isExtraTarget(
            Block block, ItemStack tool, BlockTracker tracker, Predicate<Block> harvestable) {
        Tag<org.bukkit.Material> mineable = Tag.ITEMS_AXES.isTagged(tool.getType())
                ? Tag.MINEABLE_AXE
                : Tag.ITEMS_PICKAXES.isTagged(tool.getType()) ? Tag.MINEABLE_PICKAXE : Tag.MINEABLE_SHOVEL;
        return mineable.isTagged(block.getType())
                && block.getType().isSolid() // not a rail, a vine or a snow layer
                && block.getType().getHardness() >= 0
                && !tracker.has(block, BlockTag.PLACED)
                && harvestable.test(block)
                && !(block.getState() instanceof TileState);
    }

    /**
     * The {@code count} extra copies of a thrown sword-like weapon: one at each mob of {@code around} (nearest first,
     * never the same twice). Copies left without a mob fan out beside the look, like Multishot's arrows.
     */
    public static <T> List<Copy<T>> mobCopies(int count, List<T> around, double spreadDegrees) {
        List<Copy<T>> copies = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            copies.add(i < around.size()
                    ? new Copy<>(around.get(i), 0)
                    : new Copy<>(null, Multishot.yawOffset(i - around.size(), spreadDegrees)));
        }
        return copies;
    }

    /** A callback to give to each of {@code flights} flights: {@code done} runs once, when the last one is back. */
    public static Runnable afterAll(int flights, Runnable done) {
        int[] left = {flights};
        return () -> {
            if (--left[0] == 0) {
                done.run();
            }
        };
    }
}

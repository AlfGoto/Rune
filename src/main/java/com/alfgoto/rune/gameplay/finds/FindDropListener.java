package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleSupplier;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * Drops a Find when the player digs a natural block (docs/jobs/excavation.md). A Find gives no Job XP and no Cache
 * roll: it is only an item. Blocks broken by a multi-block effect (not the one the player broke) roll at
 * {@code finds.area-multiplier}.
 *
 * <p>Block Tracking clears tags at MONITOR, so this runs on {@link RuneBlockBreakEvent} (fired from that same
 * event, while the tags are still there), like the Job XP listener.
 */
public final class FindDropListener implements Listener {

    /** Marks a Find entity that came from a dig: only those give a Trove charge when picked up. */
    static final NamespacedKey NATURAL = Objects.requireNonNull(NamespacedKey.fromString("rune:find_natural"));

    private final FindRegistry finds;
    private final ItemRegistry items;
    private final BlockTracker tracker;
    private final FindChance findChance;
    private final DoubleSupplier areaMultiplier;
    private final DoubleSupplier random;

    public FindDropListener(
            FindRegistry finds,
            ItemRegistry items,
            BlockTracker tracker,
            FindChance findChance,
            DoubleSupplier areaMultiplier) {
        this(finds, items, tracker, findChance, areaMultiplier, Math::random);
    }

    public FindDropListener(
            FindRegistry finds,
            ItemRegistry items,
            BlockTracker tracker,
            FindChance findChance,
            DoubleSupplier areaMultiplier,
            DoubleSupplier random) {
        this.random = random;
        this.finds = finds;
        this.items = items;
        this.tracker = tracker;
        this.findChance = findChance;
        this.areaMultiplier = areaMultiplier;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(RuneBlockBreakEvent event) {
        Block block = event.block();
        if (event.player().getGameMode() == GameMode.CREATIVE) {
            return; // creative breaks drop nothing
        }
        if (tracker.has(block, BlockTag.PLACED) || tracker.has(block, BlockTag.FLUID)) {
            return; // player-made blocks never give a Find
        }
        List<FindDef> candidates = finds.candidates(block.getType(), block.getBiome().getKey().getKey(), block.getY());
        if (candidates.isEmpty()) {
            return;
        }
        double area = event.cause() == BreakCause.EFFECT ? areaMultiplier.getAsDouble() : 1;
        double multiplier = findChance.multiplier(event.player(), event.item());
        double triple = findChance.tripleChance(event.player(), event.item());
        boolean thundering = block.getWorld().isThundering();
        for (FindDef def : candidates) {
            if (def.thunderstorm() && !thundering) {
                continue; // e.g. Fulgurite: only in a thunderstorm
            }
            double chance = FindRoll.chance(def.chance(), multiplier, area);
            if (FindRoll.drops(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ(), def.id(), chance)) {
                // Telluric Spade: a chance that the Find drops as a stack of 3
                drop(block, def, Stacking.rolls(triple, random) > 0 ? 3 : 1);
            }
        }
    }

    private void drop(Block block, FindDef def, int amount) {
        ItemStack stack = items.create(items.get(def.id()), amount);
        Location at = block.getLocation().add(0.5, 0.5, 0.5);
        block.getWorld().dropItemNaturally(at, stack, dropped ->
                dropped.getPersistentDataContainer().set(NATURAL, PersistentDataType.BYTE, (byte) 1));
        block.getWorld().playSound(at, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.4f);
        block.getWorld().spawnParticle(Particle.END_ROD, at, 12, 0.3, 0.3, 0.3, 0.02);
    }
}

package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.Set;
import java.util.function.DoubleSupplier;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Panner's Shovel Trait: digging natural gravel or sand has a chance to drop a gold or an iron nugget (50/50). The
 * chance is the stacked {@link #ID} Effect, in percent (above 100% gives several). Placed and fluid-made blocks
 * give nothing; creative breaks give nothing. Blocks broken by an effect (Excavator, etc.) roll at
 * {@code finds.area-multiplier}, like Finds.
 */
public final class NuggetDropListener implements Listener {

    /** Effect id: chance of a gold or iron nugget, in percent. */
    public static final String ID = "nugget_chance";

    static final Set<Material> BLOCKS = Set.of(Material.GRAVEL, Material.SAND, Material.RED_SAND);

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final DoubleSupplier areaMultiplier;
    private final DoubleSupplier random;

    public NuggetDropListener(
            ItemRegistry items,
            ToolLoadout loadout,
            BlockTracker tracker,
            DoubleSupplier areaMultiplier,
            DoubleSupplier random) {
        this.items = items;
        this.loadout = loadout;
        this.tracker = tracker;
        this.areaMultiplier = areaMultiplier;
        this.random = random;
    }

    // MONITOR: Triggers fires RuneBlockBreakEvent before Block Tracking clears its tags, so the tags are still readable.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(RuneBlockBreakEvent event) {
        Block block = event.block();
        if (!BLOCKS.contains(block.getType()) || event.player().getGameMode() == GameMode.CREATIVE) {
            return;
        }
        ItemStack tool = event.item();
        if (items.of(tool).isEmpty()) {
            return;
        }
        if (tracker.has(block, BlockTag.PLACED) || tracker.has(block, BlockTag.FLUID)) {
            return;
        }
        double area = event.cause() == BreakCause.EFFECT ? areaMultiplier.getAsDouble() : 1;
        double chance = Stacking.total(ID, loadout.sources(tool, event.player())) * area;
        int count = Stacking.rolls(chance, random);
        Location at = block.getLocation().add(0.5, 0.5, 0.5);
        for (int i = 0; i < count; i++) {
            Material nugget = random.getAsDouble() < 0.5 ? Material.GOLD_NUGGET : Material.IRON_NUGGET;
            block.getWorld().dropItemNaturally(at, new ItemStack(nugget));
        }
    }
}

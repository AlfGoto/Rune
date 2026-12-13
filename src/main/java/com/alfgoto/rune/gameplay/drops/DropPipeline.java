package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.triggers.Triggers;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import com.alfgoto.rune.foundations.triggers.BreakCause;

/**
 * The one place that changes the drops of a block (audit F3). One Bukkit listener runs fixed {@link Stage stages}:
 * Replace (Smelt, Fortune), then Multiply (Triple Ores / Logs, gems, gourds, Double Harvest), then
 * Route (Ender, Magnet, and the inventory route of Ore Pull and Sandworm). The order is the stage, never an event
 * priority. Inside a stage, steps run in registration order.
 *
 * <p>A module adds a step with {@link #register} (ADR 0004: no shared file to edit). Every step gets the
 * {@link DropContext}, with the {@link com.alfgoto.rune.foundations.triggers.BlockOrigin} of the block.
 */
public final class DropPipeline implements Listener {

    /** The fixed order of the stages. */
    public enum Stage {
        /** Changes what drops: Smelt, Fortune (Silk Touch is a BlockBreakEvent handler, not a step). */
        REPLACE,
        /** Gives more of what drops: Triple Ores / Logs, gems, gourds, Double Harvest. */
        MULTIPLY,
        /** Sends the final drops somewhere: Ender, Magnet, Ore Pull, Sandworm. */
        ROUTE
    }

    /** One step of a stage. */
    @FunctionalInterface
    public interface Step {
        void apply(DropContext context);
    }

    private final Triggers triggers;
    private final Map<Stage, List<Step>> steps = new EnumMap<>(Stage.class);
    /** Players whose area effect is running: what is left of their drops goes to the inventory. */
    private final Set<UUID> inventoryRoute = new HashSet<>();

    public DropPipeline(Triggers triggers) {
        this.triggers = triggers;
        for (Stage stage : Stage.values()) {
            steps.put(stage, new ArrayList<>());
        }
    }

    /** Adds a step to a stage. Call it when the module is enabled. */
    public void register(Stage stage, Step step) {
        steps.get(Objects.requireNonNull(stage, "stage")).add(Objects.requireNonNull(step, "step"));
    }

    /**
     * Runs {@code action} (an area break: Ore Pull, Sandworm) with the drops of the player's blocks going to their
     * inventory, in the Route stage, after Fortune, Smelt and the multipliers. What does not fit stays on the ground.
     */
    public void withInventoryRoute(Player player, Runnable action) {
        UUID id = player.getUniqueId();
        boolean added = inventoryRoute.add(id);
        try {
            action.run();
        } finally {
            if (added) {
                inventoryRoute.remove(id);
            }
        }
    }

    // HIGH: after Custom Blocks made the real drops (LOWEST).
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        run(DropContext.of(event, triggers));
    }

    /** An Allay break (D37): the vanilla XP goes to the player, not to orbs at the far spot. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (triggers.forcedCause() == BreakCause.ALLAY && event.getExpToDrop() > 0) {
            event.getPlayer().giveExp(event.getExpToDrop());
            event.setExpToDrop(0);
        }
    }

    void run(DropContext context) {
        for (Stage stage : Stage.values()) {
            for (Step step : steps.get(stage)) {
                step.apply(context);
            }
        }
        if (inventoryRoute.contains(context.player().getUniqueId())) {
            // Same loop as Magnet: what fits leaves the event, a partly fitting drop keeps only the leftover.
            MagnetListener.pull(context.player().getInventory(), context.event().getItems().iterator(), true);
        } else if (triggers.forcedCause() == BreakCause.ALLAY) {
            // The Allay's drops (after Fortune / Smelt) go to the inventory; what does not fit lands at the player's feet.
            Player player = context.player();
            MagnetListener.pull(player.getInventory(), context.event().getItems().iterator(), true);
            for (var it = context.event().getItems().iterator(); it.hasNext(); ) {
                ItemStack left = it.next().getItemStack();
                it.remove();
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
        }
    }
}

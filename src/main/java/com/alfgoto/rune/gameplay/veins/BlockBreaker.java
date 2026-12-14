package com.alfgoto.rune.gameplay.veins;

import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The one service that breaks extra blocks for a player (Veinminer, Tunneler, Treefeller, Boomerang, the Allay...).
 * Provided once ({@code ctx.get(BlockBreaker.class)}). Each block is broken as the player, with the tool in hand: it
 * fires the normal break events, so every block gives full Job XP, a Cache roll, drops (Fortune, Smelt...) and tool
 * wear (unless {@link Options#noDurability()}).
 *
 * <p>The {@link Options} say how: the {@link BreakCause} the breaks are tagged with ({@code EFFECT} by default, so a
 * multi-block effect never starts another), whether the tool loses durability, and whether a block the tool cannot
 * harvest is skipped.
 *
 * <p>Per-tick budget (D43): all breaks of the whole server share {@code area.blocks-per-tick} blocks per tick. The
 * rest waits in a queue and {@link #tick()} (called once per tick) runs it. Each player's break takes turns block by
 * block, so two players share the budget. Every block is still broken once, as the player, with all its events.
 */
public final class BlockBreaker implements Listener {

    /**
     * How a batch of blocks is broken.
     *
     * @param cause {@code TOOL} = a normal tool break (nothing is forced, another effect may start from it),
     *     {@code EFFECT} = tagged EFFECT, {@code ALLAY} = tagged ALLAY
     * @param noDurability the tool loses no durability
     * @param harvestCheck a block the tool cannot harvest is never broken
     */
    public record Options(BreakCause cause, boolean noDurability, boolean harvestCheck) {

        /** A multi-block effect: tagged EFFECT, tool wear, no harvest check (what every effect did before). */
        public static final Options EFFECT = new Options(BreakCause.EFFECT, false, false);

        /** A normal tool break (Boomerang): other effects may start from it; never breaks what the tool can't harvest. */
        public static final Options TOOL = new Options(BreakCause.TOOL, false, true);

        /** An Allay break (D37): tagged ALLAY, no durability, never breaks what the tool can't harvest. */
        public static final Options ALLAY = new Options(BreakCause.ALLAY, true, true);
    }

    private final Triggers triggers;

    private final BiPredicate<Player, Block> breaker;

    private final Predicate<ItemStack> usableTool;

    private final BiPredicate<Block, ItemStack> harvestable;

    private final Set<UUID> noDurability = new HashSet<>();

    /** One player's break waiting for its turns. */
    private static final class BreakQueue {
        private final Player player;
        private final List<Block> blocks;
        private final Options options;
        private final Predicate<ItemStack> usable;
        /** Inventory slot of the tool to break with, or -1 for the main hand. */
        private final int toolSlot;
        /** The tool in {@code toolSlot} when the break started: the rest stops when the slot holds another item. */
        private final ItemStack pinned;
        private int next;

        BreakQueue(Player player, List<Block> blocks, Options options, Predicate<ItemStack> usable, int toolSlot) {
            this.toolSlot = toolSlot;
            ItemStack start = toolSlot < 0 ? null : player.getInventory().getItem(toolSlot);
            this.pinned = start == null ? null : start.clone();
            this.player = player;
            this.blocks = List.copyOf(blocks);
            this.options = options;
            this.usable = usable;
        }

        boolean hasNext() {
            return next < blocks.size();
        }

        int remaining() {
            return blocks.size() - next;
        }
    }

    private final ArrayDeque<BreakQueue> queue = new ArrayDeque<>();

    private int blocksPerTick = Integer.MAX_VALUE; // the real value is area.blocks-per-tick (config.yml)

    private int budget = Integer.MAX_VALUE;

    private boolean draining;

    /** The production service: breaks with {@link Player#breakBlock}, tools are checked with the Item Registry. */
    public BlockBreaker(Triggers triggers, ItemRegistry items, Predicate<ItemStack> isBroken) {
        this(
                triggers,
                Player::breakBlock,
                stack -> items.of(stack).isPresent() && !isBroken.test(stack),
                Block::isPreferredTool);
    }

    /** {@code breaker} breaks one block as the player and says whether it did. Tests give their own. */
    public BlockBreaker(Triggers triggers, BiPredicate<Player, Block> breaker) {
        this(triggers, breaker, stack -> true, (block, tool) -> true);
    }

    public BlockBreaker(
            Triggers triggers,
            BiPredicate<Player, Block> breaker,
            Predicate<ItemStack> usableTool,
            BiPredicate<Block, ItemStack> harvestable) {
        this.triggers = triggers;
        this.breaker = breaker;
        this.usableTool = usableTool;
        this.harvestable = harvestable;
    }

    private BiConsumer<Player, Boolean> swapQuiet = (player, on) -> {};

    /** Called with true before and false after a hotbar tool is swapped in (the module mutes ActiveEffects). */
    public void onSwap(BiConsumer<Player, Boolean> swapQuiet) {
        this.swapQuiet = swapQuiet;
    }

    /** Sets the server-wide budget (blocks broken per tick, at least 1). */
    public void setBlocksPerTick(int blocksPerTick) {
        this.blocksPerTick = Math.max(1, blocksPerTick);
        this.budget = Math.min(budget,this.blocksPerTick);
    }

    /** Starts a new tick: refills the budget and breaks what was waiting. Call once per server tick. */
    public void tick() {
        budget = blocksPerTick;
        drain();
    }

    /** Blocks still waiting for a later tick (all players). */
    public int pending() {
        int total = 0;
        for (BreakQueue entry : queue) {
            total += entry.remaining();
        }
        return total;
    }

    /**
     * True while the player sneaks: every effect that breaks extra blocks from one block break stays off and the
     * player mines only the block they broke (docs/design-decisions.md). Read at the moment of the break.
     */
    public static boolean isSingleBlock(Player player) {
        return player.isSneaking();
    }

    /**
     * The one guard of "an area effect started by the player's own break": the break was made with a tool
     * ({@code TOOL} or the Allay's first break, not another effect) and the player is not sneaking. Every listener that starts a
     * multi-block break from a {@code RuneBlockBreakEvent} checks it first.
     */
    public static boolean startsArea(RuneBlockBreakEvent event) {
        return isToolBreak(event) && !isSingleBlock(event.player());
    }

    /** The break was made with a tool (not another effect, the Allay or bare hands). Sneaking is not checked. */
    public static boolean isToolBreak(RuneBlockBreakEvent event) {
        return event.cause() == BreakCause.TOOL || event.cause() == BreakCause.ALLAY;
    }

    /** True when {@code tool} can harvest {@code block} (Harvest Tier): the check {@link Options#harvestCheck()} makes. */
    public boolean canHarvest(Block block, ItemStack tool) {
        return harvestable.test(block, tool);
    }

    /** True when {@code stack} is a Rune Tool that is not Broken (the check every area effect makes). */
    public boolean usable(ItemStack stack) {
        return stack != null && usableTool.test(stack);
    }

    /**
     * Breaks {@code blocks} one by one for {@code player}, tagged EFFECT. Stops when the main-hand item is no longer
     * {@link #usable} (the tool broke or was swapped).
     */
    public void breakAll(Player player, List<Block> blocks) {
        breakAll(player, blocks, Options.EFFECT);
    }

    /** Like {@link #breakAll(Player, List)} with an own stop check (Cascade: no tool needed). */
    public void breakAll(Player player, List<Block> blocks, Predicate<ItemStack> usable) {
        breakAll(player, blocks, Options.EFFECT, usable);
    }

    /** Like {@link #breakAll(Player, List)} with the given {@link Options}. */
    public void breakAll(Player player, List<Block> blocks, Options options) {
        breakAll(player, blocks, options, this::usable);
    }

    /**
     * Breaks with the tool in inventory slot {@code toolSlot} (hotbar 0-8 or offhand 40) whatever the player holds
     * (Allay Runes from the hotbar). The tool is swapped into the main hand only for the duration of each
     * synchronous break and put back before the tick ends, so the client never sees it.
     */
    public void breakAll(Player player, List<Block> blocks, Options options, int toolSlot) {
        breakAll(player, blocks, options, this::usable, toolSlot);
    }

    private void breakAll(Player player, List<Block> blocks, Options options, Predicate<ItemStack> usable) {
        breakAll(player, blocks, options, usable, -1);
    }

    private void breakAll(
            Player player, List<Block> blocks, Options options, Predicate<ItemStack> usable, int toolSlot) {
        // An effect started by an Allay break (Veinminer...) stays the Allay's: no durability, drops to the player,
        // and its blocks start nothing (D37). Decided here once, so every area effect gets it for free.
        BreakCause running = triggers.forcedCause();
        if (running != null && running.byAllay() && options.cause() != BreakCause.ALLAY) {
            options = new Options(BreakCause.ALLAY_EFFECT, true, true);
        }
        queue.add(new BreakQueue(player, blocks, options, usable, toolSlot));
        drain();
    }

    /** Spends the budget left this tick, one block per queue in turn. */
    private void drain() {
        if (draining) {
            return; // a break event started another batch: it waits its turn in the queue
        }
        draining = true;
        try {
            while (budget > 0 && !queue.isEmpty()) {
                BreakQueue entry = queue.poll();
                if (step(entry)) {
                    queue.add(entry);
                }
            }
        } finally {
            draining = false;
        }
    }

    /** Breaks the next block of the queue (skipped blocks cost nothing). True when the queue has more to do. */
    private boolean step(BreakQueue entry) {
        Player player = entry.player;
        Options options = entry.options;
        while (entry.hasNext()) {
            Block block = entry.blocks.get(entry.next++);
            ItemStack tool = entry.toolSlot < 0
                    ? player.getInventory().getItemInMainHand()
                    : player.getInventory().getItem(entry.toolSlot);
            if (!player.isOnline()
                    || player.isDead()
                    || !player.getWorld().equals(block.getWorld())
                    || !entry.usable.test(tool)
                    // An Allay break costs no durability, so the tool stays similar to itself: another item = stop.
                    || (entry.pinned != null && options.noDurability() && !entry.pinned.isSimilar(tool))) {
                return false; // the tool broke or was swapped, or the player left, died or changed world: the rest stops
            }
            if (block.getType().isAir() || (options.harvestCheck() && !harvestable.test(block, tool))) {
                continue;
            }
            budget--;
            if (options.cause() == BreakCause.TOOL) {
                breakOne(player, block, options.noDurability(), entry.toolSlot);
            } else {
                triggers.as(options.cause(), () -> breakOne(player, block, options.noDurability(), entry.toolSlot));
            }
            return entry.hasNext();
        }
        return false;
    }

    private void breakOne(Player player, Block block, boolean free, int toolSlot) {
        UUID id = player.getUniqueId();
        boolean added = free && noDurability.add(id);
        var inventory = player.getInventory();
        boolean swap = toolSlot >= 0 && toolSlot != inventory.getHeldItemSlot();
        ItemStack hand = inventory.getItemInMainHand();
        if (swap) {
            swapQuiet.accept(player, true); // the swap is no change of what the player has (Worm Form must not end)
            inventory.setItemInMainHand(inventory.getItem(toolSlot));
            inventory.setItem(toolSlot, hand);
        }
        try {
            breaker.test(player, block);
        } finally {
            if (swap) {
                ItemStack used = inventory.getItemInMainHand();
                // Drops may have merged into the held stack (now in toolSlot): keep what is there, not the snapshot.
                ItemStack nowInSlot = inventory.getItem(toolSlot);
                inventory.setItemInMainHand(nowInSlot);
                inventory.setItem(toolSlot, used);
                swapQuiet.accept(player, false);
            }
            if (added) {
                noDurability.remove(id);
            }
        }
    }

    /** A break made without durability cost never reaches the tool. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onItemDamage(PlayerItemDamageEvent event) {
        if (noDurability.contains(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }
}

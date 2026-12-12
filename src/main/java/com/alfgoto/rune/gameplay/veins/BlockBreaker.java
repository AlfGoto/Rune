package com.alfgoto.rune.gameplay.veins;

import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
    private record BreakQueue(Player player, Iterator<Block> blocks, Options options, Predicate<ItemStack> usable) {}

    private final ArrayDeque<BreakQueue> queue = new ArrayDeque<>();

    private int blocksPerTick = Integer.MAX_VALUE; // the real value is area.blocks-per-tick (config.yml)

    private int left = Integer.MAX_VALUE;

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

    /** Sets the server-wide budget (blocks broken per tick, at least 1). */
    public void setBlocksPerTick(int blocksPerTick) {
        this.blocksPerTick = Math.max(1, blocksPerTick);
        this.left = Math.min(left, this.blocksPerTick);
    }

    /** Starts a new tick: refills the budget and breaks what was waiting. Call once per server tick. */
    public void tick() {
        left = blocksPerTick;
        drain();
    }

    /** Blocks still waiting for a later tick (all players). */
    public int pending() {
        int total = 0;
        for (BreakQueue job : queue) {
            total += remaining(job);
        }
        return total;
    }

    private static int remaining(BreakQueue job) {
        return job.blocks() instanceof CountingIterator counting ? counting.remaining() : 0;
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
     * ({@code TOOL}, not another effect or the Allay) and the player is not sneaking. Every listener that starts a
     * multi-block break from a {@code RuneBlockBreakEvent} checks it first.
     */
    public static boolean startsArea(RuneBlockBreakEvent event) {
        return event.cause() == BreakCause.TOOL && !isSingleBlock(event.player());
    }

    /** True when {@code stack} is a Rune Tool that is not Broken (the check every area effect makes). */
    public boolean usable(ItemStack stack) {
        return stack != null && usableTool.test(stack);
    }

    /**
     * Breaks {@code blocks} one by one for {@code player}, tagged EFFECT. Stops when the main-hand item is no longer
     * {@code usable} (the tool broke or was swapped).
     */
    public void breakAll(Player player, List<Block> blocks, Predicate<ItemStack> usable) {
        breakAll(player, blocks, Options.EFFECT, usable);
    }

    /** Like {@link #breakAll(Player, List, Predicate)} with the built-in {@link #usable(ItemStack)} check. */
    public void breakAll(Player player, List<Block> blocks, Options options) {
        breakAll(player, blocks, options, this::usable);
    }

    private void breakAll(Player player, List<Block> blocks, Options options, Predicate<ItemStack> usable) {
        queue.add(new BreakQueue(player, new CountingIterator(blocks), options, usable));
        drain();
    }

    /** A list iterator that knows how many blocks are left. */
    private static final class CountingIterator implements Iterator<Block> {
        private final List<Block> blocks;
        private int next;

        CountingIterator(List<Block> blocks) {
            this.blocks = List.copyOf(blocks);
        }

        int remaining() {
            return blocks.size() - next;
        }

        @Override
        public boolean hasNext() {
            return next < blocks.size();
        }

        @Override
        public Block next() {
            return blocks.get(next++);
        }
    }

    /** Spends the budget left this tick, one block per queue in turn. */
    private void drain() {
        if (draining) {
            return; // a break event started another batch: it waits its turn in the queue
        }
        draining = true;
        try {
            while (left > 0 && !queue.isEmpty()) {
                BreakQueue job = queue.poll();
                if (step(job)) {
                    queue.add(job);
                }
            }
        } finally {
            draining = false;
        }
    }

    /** Breaks the next block of the queue (skipped blocks cost nothing). True when the queue has more to do. */
    private boolean step(BreakQueue job) {
        Player player = job.player();
        Options options = job.options();
        while (job.blocks().hasNext()) {
            Block block = job.blocks().next();
            ItemStack tool = player.getInventory().getItemInMainHand();
            if (!player.isOnline() || !job.usable().test(tool)) {
                return false; // the tool broke or was swapped, or the player left: the rest stops
            }
            if (block.getType().isAir() || (options.harvestCheck() && !harvestable.test(block, tool))) {
                continue;
            }
            left--;
            if (options.cause() == BreakCause.TOOL) {
                breakOne(player, block, options.noDurability());
            } else {
                triggers.as(options.cause(), () -> breakOne(player, block, options.noDurability()));
            }
            return job.blocks().hasNext();
        }
        return false;
    }

    private void breakOne(Player player, Block block, boolean free) {
        UUID id = player.getUniqueId();
        boolean added = free && noDurability.add(id);
        try {
            breaker.test(player, block);
        } finally {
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

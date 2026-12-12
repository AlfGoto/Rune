package com.alfgoto.rune.gameplay.veins;

import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import java.util.HashSet;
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
        Runnable action = () -> {
            for (Block block : blocks) {
                ItemStack tool = player.getInventory().getItemInMainHand();
                if (!usable.test(tool)) {
                    return;
                }
                if (block.getType().isAir()) {
                    continue;
                }
                if (options.harvestCheck() && !harvestable.test(block, tool)) {
                    continue;
                }
                breakOne(player, block, options.noDurability());
            }
        };
        if (options.cause() == BreakCause.TOOL) {
            action.run();
        } else {
            triggers.as(options.cause(), action);
        }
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

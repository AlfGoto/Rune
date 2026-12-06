package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Makes a solid Custom Block mine like a real ore (ADR 0006). The game thinks it is a note block (hardness 0.8,
 * an axe block), so while the player mines one, a temporary modifier on their block break speed turns the note
 * block's time into the Custom Block's time: a pickaxe at its own speed over the block's hardness, slow and with
 * no drops for any other tool or a pickaxe below the needed Harvest Tier. It stacks with the speed Runes (their
 * own modifier).
 */
final class CustomMiningListener implements Listener {

    /** Vanilla note block hardness. */
    static final double NOTE_BLOCK_HARDNESS = 0.8;

    /** The modifier can never stop mining completely. */
    private static final double MIN_FACTOR = 0.0001;

    private final CustomBlocks blocks;
    private final CustomBlockRules rules;
    private final ItemRegistry items;
    private final NamespacedKey key;

    CustomMiningListener(Plugin plugin, CustomBlocks blocks, CustomBlockRules rules, ItemRegistry items) {
        this.blocks = blocks;
        this.rules = rules;
        this.items = items;
        this.key = new NamespacedKey(plugin, "custom_block_speed");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStartMining(BlockDamageEvent event) {
        AttributeInstance speed = speed(event.getPlayer());
        if (speed == null) {
            return;
        }
        speed.removeModifier(key);
        Optional<SolidRules> solid = blocks.solid(event.getBlock().getBlockData())
                .map(CustomBlock::id)
                .flatMap(rules::solid);
        if (solid.isEmpty()) {
            return;
        }
        double factor = factor(solid.get(), ToolPower.of(event.getItemInHand(), items));
        speed.addTransientModifier(
                new AttributeModifier(key, factor - 1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }

    @EventHandler
    public void onStopMining(BlockDamageAbortEvent event) {
        clear(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(BlockBreakEvent event) {
        clear(event.getPlayer());
    }

    private void clear(Player player) {
        AttributeInstance speed = speed(player);
        if (speed != null) {
            speed.removeModifier(key);
        }
    }

    private static AttributeInstance speed(Player player) {
        return player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
    }

    /**
     * The block break speed factor that turns the note block's mining time into {@code solid}'s. Per tick, vanilla
     * adds {@code toolSpeed / hardness / 30} with the right tool (and tier), {@code / 100} otherwise. On a note
     * block (needs no tool) a held axe mines at its speed and anything else at 1.
     */
    static double factor(SolidRules solid, Optional<ToolPower> tool) {
        boolean axe = tool.isPresent() && tool.get().kind() == ToolKind.AXE;
        double noteBlockPerTick = (axe ? tool.get().speed() : 1.0) / NOTE_BLOCK_HARDNESS / 30;
        boolean pickaxe = tool.isPresent() && tool.get().kind() == ToolKind.PICKAXE;
        double wanted = pickaxe
                ? tool.get().speed() / solid.hardness() / (tool.get().reaches(solid.tier()) ? 30 : 100)
                : 1.0 / solid.hardness() / 100;
        return Math.max(MIN_FACTOR, wanted / noteBlockPerTick);
    }

    /** True when {@code tool} mines {@code solid} with drops: a pickaxe of its Harvest Tier or higher. */
    static boolean harvests(SolidRules solid, Optional<ToolPower> tool) {
        return tool.isPresent() && tool.get().kind() == ToolKind.PICKAXE && tool.get().reaches(solid.tier());
    }

    /** Same as {@link #harvests(SolidRules, Optional)} for a held stack. */
    boolean harvests(SolidRules solid, ItemStack stack) {
        return harvests(solid, ToolPower.of(stack, items));
    }
}

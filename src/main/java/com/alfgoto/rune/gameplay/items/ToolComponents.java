package com.alfgoto.rune.gameplay.items;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.Tool;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.RegistryKeySet;
import io.papermc.paper.registry.set.RegistrySet;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.util.TriState;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.BlockType;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;

/**
 * Puts a Rune Tool's stats on its stack with vanilla components, so the game itself mines at that
 * Harvest Tier and speed: the {@code tool} component (same two rules as vanilla tools) and
 * {@code max_damage}.
 */
final class ToolComponents {

    private ToolComponents() {}

    static void apply(ItemStack stack, ToolStats stats) {
        if (stats.kind().isBowLike()) {
            // A bow shoots, it does not mine or hit: only the durability. Its damage is applied to the arrow.
            stack.setData(DataComponentTypes.MAX_DAMAGE, stats.durability());
            return;
        }
        // Same order as vanilla: blocks above the tier give no drops, then the kind's blocks mine at speed.
        Tool tool = Tool.tool()
                .defaultMiningSpeed(1.0f)
                .damagePerBlock(1)
                .addRule(Tool.rule(blocks(stats.tier().incorrectBlocks().getValues()), null, TriState.FALSE))
                .addRule(Tool.rule(blocks(stats.kind().mineable()), stats.speed(), TriState.TRUE))
                .build();
        stack.setData(DataComponentTypes.TOOL, tool);
        stack.setData(DataComponentTypes.MAX_DAMAGE, stats.durability());
        if (stats.attackSpeed() > 0) {
            // Player base: damage 1, attack speed 4. The modifiers are added to those.
            stack.setData(
                    DataComponentTypes.ATTRIBUTE_MODIFIERS,
                    ItemAttributeModifiers.itemAttributes()
                            .addModifier(Attribute.ATTACK_DAMAGE, modifier("attack_damage", stats.damage() - 1))
                            .addModifier(Attribute.ATTACK_SPEED, modifier("attack_speed", stats.attackSpeed() - 4))
                            .build());
        }
    }

    /**
     * Uses the vanilla base ids ({@code minecraft:base_attack_damage}, {@code minecraft:base_attack_speed}), like
     * vanilla tools: the tooltip then shows the full value ("1 Attack Damage") instead of a "+x" line, and a
     * modifier of 0 still gets its line (otherwise "When in Main Hand:" shows with nothing under it).
     */
    private static AttributeModifier modifier(String name, double amount) {
        return new AttributeModifier(
                NamespacedKey.minecraft("base_" + name),
                amount,
                AttributeModifier.Operation.ADD_NUMBER,
                EquipmentSlotGroup.MAINHAND);
    }

    private static RegistryKeySet<BlockType> blocks(Collection<Material> materials) {
        List<BlockType> types = materials.stream().map(Material::asBlockType).toList();
        return RegistrySet.keySetFromValues(RegistryKey.BLOCK, types);
    }
}

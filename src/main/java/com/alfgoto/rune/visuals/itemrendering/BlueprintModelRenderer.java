package com.alfgoto.rune.visuals.itemrendering;

import com.alfgoto.rune.gameplay.items.ItemRedrawer;
import com.alfgoto.rune.gameplay.items.RuneItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import java.util.Optional;
import java.util.function.Function;
import org.bukkit.inventory.ItemStack;

/**
 * Tells the resource pack which drawing a Blueprint stack shows: writes the Blueprint id into
 * {@code custom_model_data} {@code strings[0]}. The item definition {@code assets/rune/items/blueprint.json} picks
 * the ink drawing of that item; an id with no drawing shows the plain paper (docs/art-direction.md, "Blueprint").
 */
public final class BlueprintModelRenderer implements ItemRedrawer {

    private final Function<ItemStack, Optional<String>> blueprintIdOf;

    public BlueprintModelRenderer(Function<ItemStack, Optional<String>> blueprintIdOf) {
        this.blueprintIdOf = blueprintIdOf;
    }

    @Override
    public void redraw(ItemStack stack, RuneItem item) {
        blueprintIdOf.apply(stack).ifPresent(id -> stack.setData(
                DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelData.customModelData().addString(id).build()));
    }
}

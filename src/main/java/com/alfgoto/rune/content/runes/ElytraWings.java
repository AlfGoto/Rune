package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRedrawer;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.inventory.ItemStack;

/**
 * Keeps the vanilla {@code glider} component on a Rune chestplate in step with its data: on when it has the
 * {@code elytra} effect and is not Broken, off otherwise. It runs on every redraw, so an install, an uninstall,
 * an Upgrade, the Broken state and a repair all go through here. The game does the rest: Space opens the wings
 * of the worn chestplate, gliding wears it (with {@code PlayerItemDamageEvent}, so Unbreaking helps), and the
 * glide stops as soon as the component goes away.
 */
final class ElytraWings implements ItemRedrawer {

    static final String ID = "elytra";

    private final ToolLoadout loadout;

    ElytraWings(ToolLoadout loadout) {
        this.loadout = loadout;
    }

    @Override
    public void redraw(ItemStack stack, RuneItem item) {
        if (item.armorSpec().map(ArmorSpec::kind).orElse(null) != ArmorKind.CHESTPLATE) {
            return;
        }
        if (loadout.total(stack, ID) > 0 && !BrokenToolListener.isBroken(stack.getItemMeta(), item)) {
            stack.setData(DataComponentTypes.GLIDER);
        } else if (stack.hasData(DataComponentTypes.GLIDER)) {
            // Only when there is something to remove: MockBukkit lacks resetData and would skip the test.
            stack.resetData(DataComponentTypes.GLIDER);
        }
    }
}

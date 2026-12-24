package com.alfgoto.rune.visuals.codex;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.LoadoutRemoval;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.visuals.menu.Button;
import com.alfgoto.rune.visuals.menu.MenuBackground;
import com.alfgoto.rune.visuals.menu.MenuStrings;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The Loadout of a Rune Tool or Rune Armor piece, opened by right-clicking it in the inventory: the same altar as
 * the Runes page, with that item's slots and Capacity, and only the Runes that fit it. It edits the item that is
 * in the clicked inventory slot, so the change stays on the item (also when it is worn). When that item leaves
 * the slot, the menu closes on the next click. No slot is marked: every Active Rune of a tool fires on right-click.
 */
final class GearMenu extends LoadoutMenu {

    private final ToolLoadout loadout;
    private final ItemRegistry items;
    private final int inventorySlot;
    private final String itemId;

    /** {@code inventorySlot} is the index in the player's inventory (36 to 39 worn armor, 40 offhand). */
    GearMenu(Player player, RuneRegistry runes, ToolLoadout loadout, ItemRegistry items, int inventorySlot) {
        super(player, null, runes);
        this.loadout = loadout;
        this.items = items;
        this.inventorySlot = inventorySlot;
        this.itemId = items.of(gear()).map(RuneItem::id).orElse("");
        draw();
    }

    /** What is in the slot now (an empty stack when nothing is). */
    private ItemStack gear() {
        ItemStack stack = player.getInventory().getItem(inventorySlot);
        return stack == null ? ItemStack.empty() : stack;
    }

    @Override
    protected boolean stillValid() {
        return !itemId.isEmpty()
                && items.of(gear()).map(RuneItem::id).filter(itemId::equals).isPresent();
    }

    /** Runs {@code change} on the item in the slot and puts it back, so the change stays on the item. */
    private <T> T edit(Function<ItemStack, T> change) {
        ItemStack stack = gear();
        T result = change.apply(stack);
        player.getInventory().setItem(inventorySlot, stack);
        return result;
    }

    @Override
    protected List<ToolLoadout.Installed> installed() {
        return loadout.installed(gear());
    }

    @Override
    protected long used() {
        return loadout.used(gear());
    }

    @Override
    protected int capacity() {
        return loadout.capacity(gear());
    }

    @Override
    protected int slotCount() {
        return loadout.slots(gear());
    }

    @Override
    protected ToolLoadout.Result installRune(Rune rune, int rank) {
        return edit(stack -> loadout.install(stack, rune, rank));
    }

    @Override
    protected LoadoutRemoval uninstallRune(int slot) {
        return edit(stack -> loadout.tryUninstall(stack, slot));
    }

    @Override
    protected Optional<Component> refusal(int slot) {
        return loadout.refusal(gear(), slot);
    }

    @Override
    protected boolean fits(Rune rune) {
        return loadout.fits(gear(), rune);
    }

    /** The slot of the niche where the opened item is shown (matches {@code GEAR_ITEM} in menus.py). */
    static final int ITEM_SLOT = 9;

    /** The item's name in the player's language, in its Rarity colour after its gem (see {@link #titleRarity}). */
    @Override
    protected String title(MenuStrings text) {
        return items.of(gear())
                .map(item -> text.get(item.translationKey(), item.fallbackName()))
                .orElseGet(() -> text.get("rune.menu.gear.title", "Gear Loadout"));
    }

    @Override
    protected Optional<Rarity> titleRarity() {
        return items.of(gear()).map(RuneItem::rarity);
    }

    @Override
    protected MenuBackground background() {
        return MenuBackground.gear(slotCount());
    }

    @Override
    protected boolean sealedSockets() {
        return true;
    }

    /** A copy of the opened item in the niche, so the player sees which piece of gear this is (display only). */
    @Override
    protected Map<Integer, Button> extras() {
        ItemStack shown = gear();
        return shown.isEmpty() ? Map.of() : Map.of(ITEM_SLOT, new Button(shown.clone(), p -> {}));
    }

    @Override
    protected Component noSlotMessage() {
        return error("rune.menu.gear.no_slot", "All %s Rune slots of this item are used.",
                Component.text(loadout.slots(gear())));
    }

    @Override
    protected Component cannotMessage() {
        return error("rune.menu.gear.cannot", "This Rune doesn't fit this item.");
    }
}

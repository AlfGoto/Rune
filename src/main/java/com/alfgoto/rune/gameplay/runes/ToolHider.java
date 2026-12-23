package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Installed;
import com.alfgoto.rune.gameplay.traits.CopperOxidation;
import com.alfgoto.rune.text.Text;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * Hides the tool of a player while one of its Runes is active (a Rune built with {@link RuneSpec#hidesTool()}):
 * the item model of the tool in the main hand becomes {@code rune:hidden} (empty, pack {@code items/hidden.json}),
 * so hand, hotbar and cursor show nothing. Only the model changes: the id and the Runes stay on the stack, so the
 * Rune is still found and its toggle still works.
 *
 * <p>The module of the Rune keeps its own state and says when it is active with {@link #activeWhen} (no second
 * copy of it here). The real model comes back as soon as the stack is not the held tool of an active Rune: the Rune
 * ends, another slot is selected, the tool is moved, dropped or put in a chest. {@link #sync} also fixes any stack
 * left on {@code rune:hidden} (a crash), on join and every few ticks, so a hidden model never stays on an item.
 */
public final class ToolHider {

    /** The empty item model (pack: items/hidden.json). */
    public static final NamespacedKey HIDDEN_MODEL = new NamespacedKey(Text.NAMESPACE, "hidden");

    private final ToolLoadout loadout;
    private final ItemRegistry items;
    private final CopperOxidation copper;
    private final Map<String, Predicate<Player>> activeWhen = new HashMap<>();
    private final List<BiPredicate<Player, ItemStack>> extraRules = new ArrayList<>();

    public ToolHider(Plugin plugin, ToolLoadout loadout, ItemRegistry items, CopperOxidation copper) {
        this.loadout = loadout;
        this.items = items;
        this.copper = copper;
    }

    /** Tells the service when the Rune {@code runeId} is active for a player (its toggle or duration is on). */
    public void activeWhen(String runeId, Predicate<Player> active) {
        activeWhen.put(runeId, active);
    }

    /**
     * For a tool whose effect is a built-in Trait, not an installed Rune (the God Emperor of Sand): hides the held
     * {@code stack} of {@code player} when the rule is true.
     */
    public void hideWhen(BiPredicate<Player, ItemStack> rule) {
        extraRules.add(rule);
    }

    /** Whether {@code stack}, held in the main hand by {@code player}, carries an active Rune that hides it. */
    boolean shouldHide(Player player, @Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasItemMeta()) {
            return false;
        }
        if (extraRules.stream().anyMatch(rule -> rule.test(player, stack))) {
            return true;
        }
        for (Installed installed : loadout.installed(stack)) {
            Predicate<Player> active = activeWhen.get(installed.rune().id());
            if (installed.rune().hidesToolWhenActive() && active != null && active.test(player)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the stack has the empty model. */
    public static boolean isHidden(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasItemMeta()
                && HIDDEN_MODEL.equals(stack.getItemMeta().getItemModel());
    }

    /** Hides the held tool if it should be, and gives the real model back to every other hidden stack. */
    public void sync(Player player) {
        PlayerInventory inventory = player.getInventory();
        int held = inventory.getHeldItemSlot();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.isEmpty() || !stack.hasItemMeta()) {
                continue;
            }
            boolean hidden = isHidden(stack);
            boolean want = slot == held && shouldHide(player, stack);
            if (want && !hidden) {
                stack.editMeta(meta -> meta.setItemModel(HIDDEN_MODEL));
                inventory.setItem(slot, stack);
            } else if (hidden && !want && restore(stack)) {
                inventory.setItem(slot, stack);
            }
        }
        ItemStack cursor = player.getItemOnCursor();
        if (restore(cursor)) {
            player.setItemOnCursor(cursor);
        }
    }

    /** Gives the real model back to every hidden stack of {@code player} (quit, shutdown). */
    public void restoreAll(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (restore(stack)) {
                inventory.setItem(slot, stack);
            }
        }
        ItemStack cursor = player.getItemOnCursor();
        if (restore(cursor)) {
            player.setItemOnCursor(cursor);
        }
    }

    /** Gives the real model back to every hidden stack of an inventory (a chest the tool was put in). */
    public void restoreAll(Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (restore(stack)) {
                inventory.setItem(slot, stack);
            }
        }
    }

    /**
     * Puts the real model back on the stack (in place), when it is hidden. A Copper tool keeps its stage and wax.
     * Returns whether it changed.
     */
    public boolean restore(@Nullable ItemStack stack) {
        if (!isHidden(stack)) {
            return false;
        }
        var item = items.of(stack);
        if (item.isEmpty()) {
            // Not a Rune item (should not happen): drop the model so it shows as its vanilla item.
            stack.editMeta(meta -> meta.setItemModel(null));
            return true;
        }
        NamespacedKey model = copper.copperTool(stack).isPresent()
                ? new NamespacedKey(
                        Text.NAMESPACE, CopperOxidation.model(item.get(), copper.stage(stack), copper.waxed(stack)))
                : item.get().modelKey();
        stack.editMeta(meta -> meta.setItemModel(model));
        return true;
    }
}

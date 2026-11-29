package com.alfgoto.rune.gameplay.crafting;

import com.alfgoto.rune.text.Text;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.plugin.Plugin;

/**
 * Rank-up at the vanilla smithing table: 3 Runes in the 3 input slots show the next Rank in the output slot.
 * Taking it is free and uses one Rune from each slot. A click stacks results on the cursor; a shift-click
 * crafts as many as possible into the inventory.
 *
 * <p>The smithing table only accepts items that some smithing recipe accepts, so one hidden smithing recipe
 * accepts every material a Rune is built on in all 3 slots. Its result is never shown: this listener
 * replaces it. The output slot is handled by hand, because vanilla would otherwise decide what can be taken.
 */
public final class RankUpListener implements Listener {

    private final Plugin plugin;
    private final RankUp rankUp;
    private final Supplier<Set<Material>> runeMaterials;
    private NamespacedKey recipeKey;
    private Set<Material> recipeMaterials = Set.of();

    /** {@code runeMaterials} gives the vanilla materials of all Runes; read when the recipe is registered. */
    public RankUpListener(Plugin plugin, RankUp rankUp, Supplier<Set<Material>> runeMaterials) {
        this.plugin = plugin;
        this.rankUp = rankUp;
        this.runeMaterials = runeMaterials;
    }

    /** Registers the hidden smithing recipe. Call it once every Rune is registered. */
    public void registerRecipe() {
        Set<Material> materials = new LinkedHashSet<>(runeMaterials.get());
        if (materials.isEmpty()) {
            return;
        }
        recipeMaterials = materials;
        recipeKey = new NamespacedKey(plugin, "rank_up");
        RecipeChoice choice = new RecipeChoice.MaterialChoice(materials.toArray(Material[]::new));
        Bukkit.addRecipe(new SmithingTransformRecipe(recipeKey, new ItemStack(Material.PAPER), choice, choice, choice));
    }

    public void unregisterRecipe() {
        if (recipeKey != null) {
            Bukkit.removeRecipe(recipeKey);
            recipeKey = null;
        }
    }

    @EventHandler
    public void onPrepare(PrepareSmithingEvent event) {
        SmithingInventory inventory = event.getInventory();
        RankUp.Plan plan = plan(inventory);
        if (plan.refusal() == RankUp.Refusal.NOT_RUNES) {
            if (matchesHiddenRecipe(inventory)) {
                // Plain items of a Rune's material (with or without a Rune) match the hidden recipe: never
                // let vanilla's result be taken, it would eat the items.
                event.setResult(null);
            }
            return; // otherwise not ours: vanilla (and other plugins) decide
        }
        if (!plan.valid()) {
            event.setResult(null);
            return;
        }
        event.setResult(rankUp.preview(plan));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory() instanceof SmithingInventory inventory)
                || event.getSlotType() != InventoryType.SlotType.RESULT
                || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        RankUp.Plan plan = plan(inventory);
        if (plan.refusal() == RankUp.Refusal.NOT_RUNES) {
            if (matchesHiddenRecipe(inventory)) {
                event.setCancelled(true);
            }
            return;
        }
        event.setCancelled(true);
        if (plan.refusal() == RankUp.Refusal.DIFFERENT) {
            say(player, "rune.rank_up.different", "The 3 Runes must be the same Rune at the same Rank.");
            return;
        }
        if (plan.refusal() == RankUp.Refusal.MAX_RANK) {
            say(player, "rune.rank_up.max_rank", "This Rune is already at its Max Rank.");
            return;
        }
        ItemStack result = rankUp.result(plan);
        int made;
        ClickType click = event.getClick();
        if (click == ClickType.LEFT || click == ClickType.RIGHT) {
            // Plain click: 1 Rune on the cursor, which must be empty or hold the same Rune at the same Rank.
            ItemStack cursor = event.getCursor();
            if (cursor.isEmpty()) {
                player.setItemOnCursor(result);
            } else if (cursor.isSimilar(result) && cursor.getAmount() < cursor.getMaxStackSize()) {
                ItemStack stacked = cursor.clone();
                stacked.setAmount(cursor.getAmount() + 1);
                player.setItemOnCursor(stacked);
            } else {
                say(player, "rune.rank_up.cursor_full", "Your cursor holds another item.");
                return;
            }
            made = 1;
        } else if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
            // Shift-click: as many as the 3 slots and the inventory allow, straight into the inventory.
            int most = Math.min(
                    inventory.getItem(0).getAmount(),
                    Math.min(inventory.getItem(1).getAmount(), inventory.getItem(2).getAmount()));
            made = Math.min(most, roomFor(player, result));
            if (made <= 0) {
                say(player, "rune.rank_up.inventory_full", "Your inventory is full.");
                return;
            }
            ItemStack given = result.clone();
            given.setAmount(made);
            // Only consume inputs for what was really given.
            made -= player.getInventory().addItem(given).values().stream()
                    .mapToInt(ItemStack::getAmount)
                    .sum();
            if (made <= 0) {
                say(player, "rune.rank_up.inventory_full", "Your inventory is full.");
                return;
            }
        } else {
            return; // number keys, drop, double-click, middle-click stay refused
        }
        for (int slot = 0; slot < 3; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getAmount() <= made) {
                inventory.setItem(slot, null);
            } else {
                stack.setAmount(stack.getAmount() - made);
                inventory.setItem(slot, stack);
            }
        }
        Component runeName = Component.translatable(Text.key("item", plan.rune().id()));
        if (made > 1) {
            player.sendMessage(Text.translatable(
                    "rune.rank_up.done_many",
                    "Ranked up %s to Rank %s (x%s).",
                    runeName,
                    Component.text(plan.fromRank() + 1),
                    Component.text(made)));
        } else {
            player.sendMessage(Text.translatable(
                    "rune.rank_up.done", "Ranked up %s to Rank %s.", runeName, Component.text(plan.fromRank() + 1)));
        }
        // The inputs changed and no prepare event fires: show the next preview now (stacked Runes can
        // still rank up), or clear the slot when nothing is left to rank up.
        RankUp.Plan next = plan(inventory);
        inventory.setResult(next.valid() ? rankUp.preview(next) : null);
        player.updateInventory();
    }

    /** True when the 3 slots all hold a material of the hidden recipe: vanilla would show (and eat) its result. */
    private boolean matchesHiddenRecipe(SmithingInventory inventory) {
        if (recipeKey == null) {
            return false;
        }
        for (int slot = 0; slot < 3; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.isEmpty() || !recipeMaterials.contains(stack.getType())) {
                return false;
            }
        }
        return true;
    }

    /** How many of {@code result} fit in the player's inventory (free slots and partial stacks). */
    private static int roomFor(Player player, ItemStack result) {
        int room = 0;
        for (ItemStack slot : player.getInventory().getStorageContents()) {
            if (slot == null || slot.isEmpty()) {
                room += result.getMaxStackSize();
            } else if (slot.isSimilar(result)) {
                room += Math.max(0, slot.getMaxStackSize() - slot.getAmount());
            }
        }
        return room;
    }

    private RankUp.Plan plan(SmithingInventory inventory) {
        return rankUp.plan(inventory.getItem(0), inventory.getItem(1), inventory.getItem(2));
    }

    private static void say(Player player, String key, String english) {
        player.sendMessage(Text.translatable(key, english).color(NamedTextColor.RED));
    }
}

package com.alfgoto.rune.gameplay.crafting;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Text;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A locked recipe cannot be crafted: the result is removed and the craft is cancelled.
 * The server only matches Rune ingredients by base material, so the real recipe is found with
 * {@link RecipeBook#match}: a grid with the right materials but the wrong Rune items makes nothing.
 * An unlocked Rune recipe gets a fresh result, so it goes through the redrawers (name, lore) like /rune give.
 *
 * <p>Upgrade: when the ingredients are Rune gear with installed Runes, the result keeps the Runes that fit its
 * slots and Capacity. The rest go to the player's inventory, or drop on the ground if it is full. Only a plain
 * left or right click is allowed for an Upgrade that has Runes to carry over: shift-click would craft many
 * results, and number keys or drop would move the result without a clean single craft. A craft that would take
 * off a Rune held by a guard (a locked Cursed Rune the result can't hold) is refused, with the reason.
 */
public final class CraftingListener implements Listener {

    private final RecipeBook book;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final RuneRegistry runes;

    public CraftingListener(RecipeBook book, ItemRegistry items, ToolLoadout loadout, RuneRegistry runes) {
        this.book = book;
        this.items = items;
        this.loadout = loadout;
        this.runes = runes;
    }

    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        if (event.getRecipe() == null) {
            return;
        }
        CraftingRecipe recipe = book.match(event.getInventory().getMatrix()).orElse(null);
        if (recipe == null) {
            if (book.of(event.getRecipe()).isPresent()) {
                event.getInventory().setResult(null);
            }
            return;
        }
        if (book.isUnlocked(event.getView().getPlayer().getUniqueId(), recipe)) {
            ItemStack result = items.create(items.get(recipe.result()), recipe.amount());
            carryOver(event.getInventory(), result);
            event.getInventory().setResult(result);
        } else {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler
    public void onCraft(CraftItemEvent event) {
        if (event.getRecipe() == null) {
            return;
        }
        CraftingRecipe recipe = book.match(event.getInventory().getMatrix()).orElse(null);
        if (recipe == null && book.of(event.getRecipe()).isEmpty()) {
            return; // a vanilla craft
        }
        HumanEntity who = event.getWhoClicked();
        if (recipe == null || !book.isUnlocked(who.getUniqueId(), recipe)) {
            event.setCancelled(true);
            return;
        }
        ItemStack result = items.create(items.get(recipe.result()), recipe.amount());
        ToolLoadout.Upgrade upgrade = carryOver(event.getInventory(), result);
        if (upgrade == null) {
            return; // nothing to carry over
        }
        if (upgrade.refusal().isPresent()) {
            event.setCancelled(true);
            who.sendMessage(Text.translatable(
                            "rune.curse_lock.upgrade", "The new item can't hold this Rune: craft refused.")
                    .color(NamedTextColor.RED));
            who.sendMessage(upgrade.refusal().get());
            return;
        }
        if (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) {
            event.setCancelled(true);
            return;
        }
        event.setCurrentItem(result);
    }

    /**
     * Gives back the Runes that did not fit, only when the craft really happens (no other listener cancelled
     * it), so a cancelled craft never duplicates Runes. The grid is still full at this point.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraftDone(CraftItemEvent event) {
        CraftingRecipe recipe = event.getRecipe() == null
                ? null
                : book.match(event.getInventory().getMatrix()).orElse(null);
        if (recipe == null) {
            return;
        }
        ItemStack result = items.create(items.get(recipe.result()), recipe.amount());
        ToolLoadout.Upgrade upgrade = carryOver(event.getInventory(), result);
        if (upgrade == null) {
            return;
        }
        HumanEntity who = event.getWhoClicked();
        for (ToolLoadout.Installed back : upgrade.overflow()) {
            ItemStack stack = runes.create(back.rune(), back.rank());
            who.getInventory().addItem(stack).values()
                    .forEach(left -> who.getWorld().dropItemNaturally(who.getLocation(), left));
        }
    }

    /**
     * Installs on {@code result} the Runes of the Rune gear in the grid. Returns the Runes that did not fit (all
     * of them when the result is not a Rune Tool) with a possible refusal, or null when there is nothing to carry
     * over.
     */
    private ToolLoadout.@Nullable Upgrade carryOver(CraftingInventory inventory, ItemStack result) {
        List<ItemStack> sources = new ArrayList<>();
        for (ItemStack stack : inventory.getMatrix()) {
            if (stack != null && !loadout.installed(stack).isEmpty()) {
                sources.add(stack);
            }
        }
        if (sources.isEmpty()) {
            return null;
        }
        return loadout.upgrade(result, sources);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        book.sync(event.getPlayer());
    }
}

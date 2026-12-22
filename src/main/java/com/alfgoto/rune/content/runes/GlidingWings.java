package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.items.ArmorComponents;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;

/**
 * The wings of a gliding Rune chestplate show only in the air (docs/jobs/agility.md). The {@code wings} layer of an
 * equipment asset also shows on the ground, so the worn chestplate keeps its normal asset there and takes
 * {@code <asset>_gliding} (the same chestplate plus the wings, a file of the pack) while gliding. Only the worn look
 * changes. It never stays on a stack that is not worn by a gliding player: taken off, dropped, death, quit, and a
 * crash (fixed on join).
 */
final class GlidingWings implements Listener {

    /** The equipment asset with wings of {@code <asset>} is {@code <asset>_gliding}. */
    static final String SUFFIX = "_gliding";

    /** The base of a chestplate with the vanilla (leather) look. */
    static final String VANILLA_LOOK = "rune:leather";

    /** How often the glides that end with no event (death, teleport) are caught. */
    static final int PERIOD_TICKS = 5;

    /** The chestplate slot of a player inventory. */
    private static final int CHEST_SLOT = 38;

    private final Plugin plugin;
    private final ItemRegistry items;
    /** Players who got wings: only their inventory is searched for a chestplate to fold. */
    private final Set<UUID> winged = new HashSet<>();

    GlidingWings(Plugin plugin, ItemRegistry items) {
        this.plugin = plugin;
        this.items = items;
    }

    /** Runs for every player on the beat: one who neither glides nor has wings costs no item lookup. */
    void sync(Player player) {
        if (!player.isGliding() && !winged.contains(player.getUniqueId())) {
            return;
        }
        apply(player, player.isGliding() && !player.isDead());
    }

    /**
     * Wings on the worn chestplate while {@code gliding}, on no other stack of the player. The stacks an inventory
     * gives are mirrors: changing them in place changes the item.
     */
    private void apply(Player player, boolean gliding) {
        ItemStack chest = player.getInventory().getChestplate();
        if (!gliding) {
            fold(chest);
        } else if (spread(chest)) {
            winged.add(player.getUniqueId());
        }
        if (winged.contains(player.getUniqueId())) {
            foldCarried(player);
            if (!gliding) {
                winged.remove(player.getUniqueId());
            }
        }
    }

    /** Every stack of the player but the worn chestplate. */
    private void foldCarried(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (slot != CHEST_SLOT) {
                fold(inventory.getItem(slot));
            }
        }
        fold(player.getItemOnCursor());
    }

    private void foldAll(Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            fold(inventory.getItem(slot));
        }
    }

    /** Puts the wings on the stack (in place) when it is a Rune chestplate that glides. Returns whether it changed. */
    private boolean spread(ItemStack stack) {
        Optional<RuneItem> item = chestplate(stack);
        if (item.isEmpty() || !stack.hasData(DataComponentTypes.GLIDER) || hasWings(stack)) {
            return false;
        }
        String base = item.get().armorSpec().flatMap(ArmorSpec::equipmentId).orElse(VANILLA_LOOK);
        ArmorComponents.wear(stack, ArmorKind.CHESTPLATE, base + SUFFIX);
        return true;
    }

    /** Gives the stack its normal look back (in place). Returns whether it changed. */
    private boolean fold(ItemStack stack) {
        Optional<RuneItem> item = chestplate(stack);
        if (item.isEmpty() || !hasWings(stack)) {
            return false;
        }
        ArmorComponents.wear(
                stack,
                ArmorKind.CHESTPLATE,
                item.get().armorSpec().flatMap(ArmorSpec::equipmentId).orElse(null));
        return true;
    }

    private Optional<RuneItem> chestplate(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return items.of(stack)
                .filter(item -> item.armorSpec().map(ArmorSpec::kind).orElse(null) == ArmorKind.CHESTPLATE);
    }

    private static boolean hasWings(ItemStack stack) {
        Equippable equippable = stack.getData(DataComponentTypes.EQUIPPABLE);
        return equippable != null
                && equippable.assetId() != null
                && equippable.assetId().asString().endsWith(SUFFIX);
    }

    /** The glide is not set on the player yet: the event says where it goes. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (event.getEntity() instanceof Player player) {
            apply(player, event.isGliding());
        }
    }

    /** Moved in the air (another slot, the cursor, a chest): fixed once the click is done. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            afterInventoryChange(player, event.getView().getTopInventory());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            afterInventoryChange(player, event.getView().getTopInventory());
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            afterInventoryChange(player, event.getInventory());
        }
    }

    private void afterInventoryChange(Player player, Inventory top) {
        if (!winged.contains(player.getUniqueId())) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (top != player.getInventory() && top.getType() != InventoryType.CRAFTING) {
                foldAll(top);
            }
            if (player.isOnline()) {
                sync(player);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Item drop = event.getItemDrop();
        ItemStack stack = drop.getItemStack();
        if (fold(stack)) {
            drop.setItemStack(stack);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().forEach(this::fold);
        apply(event.getEntity(), false);
    }

    /** Wings left by a crash or a server stop. A player who joins in the air gets them again on the next beat. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        winged.add(event.getPlayer().getUniqueId());
        apply(event.getPlayer(), false);
    }

    /** Nothing is saved with wings. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        apply(event.getPlayer(), false);
    }
}

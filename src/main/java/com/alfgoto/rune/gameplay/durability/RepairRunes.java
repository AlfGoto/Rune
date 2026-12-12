package com.alfgoto.rune.gameplay.durability;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.plugin.Plugin;

/**
 * The repair Runes. Mending turns picked-up vanilla XP into durability (the value is durability per XP point).
 * Renewal repairs durability over time (the value is durability per interval). Both work on the Rune Tool in the
 * main hand and on the Rune Armor the player wears, and never repair a Broken item (that still needs the anvil).
 */
public final class RepairRunes implements Listener, Runnable {

    /** Effect id of Mending: durability per XP point. */
    public static final String MENDING = "mending";

    /** Effect id of Renewal: durability per interval. */
    public static final String RENEWAL = "renewal";

    private static final List<EquipmentSlot> SLOTS = List.of(
            EquipmentSlot.HAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private final Plugin plugin;
    private final ToolLoadout loadout;
    private final ActiveEffects active;
    private final BrokenToolListener broken;

    public RepairRunes(Plugin plugin, ToolLoadout loadout, ActiveEffects active, BrokenToolListener broken) {
        this.plugin = plugin;
        this.loadout = loadout;
        this.active = active;
        this.broken = broken;
    }

    /** Renewal: called once per interval. */
    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            renew(player);
        }
    }

    /** One Renewal step for one player. */
    public void renew(Player player) {
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getInventory().getItem(slot);
            int points = value(RENEWAL, slot, stack, player);
            if (points > 0 && repairable(stack)) {
                player.getInventory().setItem(slot, repaired(stack, points));
            }
        }
    }

    /** Mending: the XP of a picked-up orb repairs gear first; only the rest fills the bar. */
    @EventHandler
    public void onExperience(PlayerExpChangeEvent event) {
        Player player = event.getPlayer();
        int xp = event.getAmount();
        for (EquipmentSlot slot : SLOTS) {
            if (xp <= 0) {
                break;
            }
            ItemStack stack = player.getInventory().getItem(slot);
            int perXp = value(MENDING, slot, stack, player);
            if (perXp <= 0 || !repairable(stack)) {
                continue;
            }
            int damage = ((Damageable) stack.getItemMeta()).getDamage();
            int spent = Math.min(xp, (damage + perXp - 1) / perXp);
            player.getInventory().setItem(slot, repaired(stack, spent * perXp));
            xp -= spent;
        }
        event.setAmount(xp);
    }

    /** The stacked value of {@code effectId} on the item in {@code slot} (0 if it is not Rune gear). */
    private int value(String effectId, EquipmentSlot slot, ItemStack stack, Player player) {
        if (stack == null || !loadout.isGear(stack)) {
            return 0;
        }
        if (slot == EquipmentSlot.HAND) {
            return (int) Stacking.total(effectId, active.tool(player));
        }
        return active.perPiece(player, effectId).get(slot).intValue();
    }

    /** Whether a repair Rune may fix this item: Rune gear, damaged and not Broken. */
    private boolean repairable(ItemStack stack) {
        return stack != null
                && loadout.isGear(stack)
                && !broken.isBroken(stack)
                && stack.getItemMeta() instanceof Damageable meta
                && meta.getDamage() > 0;
    }

    private static ItemStack repaired(ItemStack stack, int points) {
        Damageable meta = (Damageable) stack.getItemMeta();
        meta.setDamage(Math.max(0, meta.getDamage() - points));
        stack.setItemMeta(meta);
        return stack;
    }
}

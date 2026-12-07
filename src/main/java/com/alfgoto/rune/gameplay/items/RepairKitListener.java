package com.alfgoto.rune.gameplay.items;

import com.alfgoto.rune.text.Rarity;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.inventory.view.AnvilView;

/**
 * Anvil repair of Rune gear with Repair Kits. Each kit restores {@code fraction} of the max durability for
 * {@code levelsPerKit} vanilla levels, with no prior-work penalty. A Broken piece can be repaired (armor gets its
 * protection back). Planks and leather only repair Common Rune gear: Uncommon and above get no result.
 */
public final class RepairKitListener implements Listener {

    public static final String KIT_ID = "repair_kit";

    private final ItemRegistry items;
    private final double fraction;
    private final int levelsPerKit;

    public RepairKitListener(ItemRegistry items, double fraction, int levelsPerKit) {
        if (fraction <= 0 || fraction > 1) {
            throw new IllegalArgumentException("Repair Kit fraction must be in ]0, 1], got " + fraction);
        }
        if (levelsPerKit < 0) {
            throw new IllegalArgumentException("Repair Kit levels must be 0 or more, got " + levelsPerKit);
        }
        this.items = items;
        this.fraction = fraction;
        this.levelsPerKit = levelsPerKit;
    }

    /** Durability one kit restores for a piece with {@code maxDamage}: at least 1. */
    static int perKit(int maxDamage, double fraction) {
        return Math.max(1, (int) Math.round(maxDamage * fraction));
    }

    /** Kits really used: as many as needed to be full, at most {@code available}. */
    static int kitsUsed(int damage, int perKit, int available) {
        return Math.min(available, (damage + perKit - 1) / perKit);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent event) {
        AnvilInventory anvil = event.getInventory();
        ItemStack left = anvil.getFirstItem();
        ItemStack right = anvil.getSecondItem();
        if (left == null || right == null) {
            return;
        }
        RuneItem gear = items.of(left).orElse(null);
        if (gear == null || (gear.toolSpec().isEmpty() && gear.armorSpec().isEmpty())) {
            return;
        }
        if (items.of(right).map(item -> item.id().equals(KIT_ID)).orElse(false)) {
            repairWithKits(event, left, right);
        } else if (gear.rarity() != Rarity.COMMON && items.of(right).isEmpty() && isVanillaRepairMaterial(right)) {
            event.setResult(null);
        }
    }

    private static boolean isVanillaRepairMaterial(ItemStack stack) {
        return Tag.PLANKS.isTagged(stack.getType()) || stack.getType() == Material.LEATHER;
    }

    private void repairWithKits(PrepareAnvilEvent event, ItemStack left, ItemStack right) {
        if (!(left.getItemMeta() instanceof Damageable meta) || !meta.hasMaxDamage() || meta.getDamage() <= 0) {
            event.setResult(null);
            return;
        }
        int step = perKit(meta.getMaxDamage(), fraction);
        int kits = kitsUsed(meta.getDamage(), step, right.getAmount());
        ItemStack result = left.clone();
        result.editMeta(Damageable.class, m -> m.setDamage(Math.max(0, m.getDamage() - kits * step)));
        result.editMeta(Repairable.class, m -> m.setRepairCost(0));
        items.of(result).flatMap(items::armorStats).ifPresent(stats -> ArmorComponents.apply(result, stats));
        items.redraw(result);
        event.setResult(result);
        AnvilView view = event.getView();
        view.setRepairItemCountCost(kits);
        view.setRepairCost(kits * levelsPerKit);
    }
}

package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The Warden Pickaxe Trait (docs/jobs/mining.md): the tool in hand pings a sonar by itself (no
 * block to break) that outlines all ores within a radius. The effect value is the radius in blocks (16). It only
 * fires an {@link OreRevealEvent}: the Visuals family draws the outline, so nothing in the world changes.
 */
public final class SonarPing {

    public static final String EFFECT_ID = "warden_sonar";

    /** The biggest scan radius, in blocks. */
    public static final int MAX_RADIUS = 16;

    private final ItemRegistry items;
    private final ActiveEffects active;
    private final Predicate<ItemStack> isBroken;
    private final int ticks;

    public SonarPing(ItemRegistry items, ActiveEffects active, Predicate<ItemStack> isBroken, int seconds) {
        this.items = items;
        this.active = active;
        this.isBroken = isBroken;
        this.ticks = Math.max(1, seconds) * 20;
    }

    /** Pings around {@code player} if the tool in the main hand has the {@code warden_sonar} effect. */
    public void ping(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (items.of(tool).isEmpty() || isBroken.test(tool)) {
            return;
        }
        int radius = (int) Math.min(
                MAX_RADIUS, Math.floor(Stacking.total(EFFECT_ID, active.tool(player))));
        if (radius < 1) {
            return;
        }
        List<Block> ores = OreScan.find(player.getLocation().getBlock(), radius);
        if (!ores.isEmpty()) {
            EffectUsedEvent.fire(player, EFFECT_ID, player.getLocation().add(0, 1, 0), List.of(), radius);
            player.getServer().getPluginManager().callEvent(new OreRevealEvent(player, ores, ticks));
        }
    }
}

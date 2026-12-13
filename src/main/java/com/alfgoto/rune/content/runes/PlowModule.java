package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Plow / Labour (docs/jobs/farming.md, D26): an Uncommon Active hoe Rune. A right-click on a block tills every
 * dirt / grass block a hoe can till in a flat square around it (same height only). The Effect value is the square's
 * radius (1 / 2 / 3 / 4 = 3×3 … 9×9); the cooldown is fixed and short. Sneaking fires nothing (plain tool, vanilla
 * tilling). Tilling is not a break or a place: nothing is tagged {@code placed}. Numbers: config {@code runes.plow}.
 */
@AutoService(RuneModule.class)
public final class PlowModule implements RuneModule {

    private static final String ID = "plow";
    /** How far the click looks for the block to till (survival reach). */
    private static final int REACH = 6;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.HOE))
                // Square side: 3 / 5 / 7 / 9.
                .describe("size", rank -> 2 * rank + 1)
                .active(PlowModule::effect)
                .register();
    }

    private static Effect<RuneClickEvent> effect() {
        return Effect.builder(ID, EffectTriggers.CLICK)
                // Nothing tillable under the crosshair: nothing happens and no cooldown.
                .when(context -> {
                    Block target = context.player().getTargetBlockExact(REACH);
                    return target != null && !targets(target, (int) context.value()).isEmpty();
                })
                .does(context -> {
                    Player player = context.player();
                    Block target = player.getTargetBlockExact(REACH);
                    if (target == null) {
                        return;
                    }
                    List<Block> tilled = new ArrayList<>();
                    for (Block block : targets(target, (int) context.value())) {
                        if (till(player, block)) {
                            tilled.add(block);
                        }
                    }
                    if (tilled.isEmpty()) {
                        return;
                    }
                    EffectUsedEvent.fire(player, ID, target.getLocation().add(0.5, 1, 0.5), tilled, context.value());
                });
    }

    /** The blocks a hoe can till in a flat square of {@code radius} around {@code center}, at its height. */
    public static List<Block> targets(Block center, int radius) {
        List<Block> out = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.square(radius, Shapes.NO_CAP)) {
            Block block = offset.of(center);
            if (canTill(block)) {
                out.add(block);
            }
        }
        return out;
    }

    /** Dirt, grass and path become farmland, coarse dirt becomes dirt, as with a hoe; air must be above. */
    public static boolean canTill(Block block) {
        return switch (block.getType()) {
            case DIRT, GRASS_BLOCK, DIRT_PATH, COARSE_DIRT -> block.getRelative(0, 1, 0).getType().isAir();
            default -> false;
        };
    }

    /**
     * Tills one block. A {@link BlockPlaceEvent} is fired (hoe in hand, so Block Tracking keeps the tags), so claims
     * and protection plugins can refuse it: a refused block goes back as it was.
     */
    private static boolean till(Player player, Block block) {
        BlockState replaced = block.getState();
        block.setType(block.getType() == Material.COARSE_DIRT ? Material.DIRT : Material.FARMLAND);
        BlockPlaceEvent place = new BlockPlaceEvent(
                block, replaced, block, player.getInventory().getItemInMainHand(), player, true, EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(place);
        if (place.isCancelled() || !place.canBuild()) {
            replaced.update(true, false);
            return false;
        }
        return true;
    }
}

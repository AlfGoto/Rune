package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.trees.TreeScan;
import com.alfgoto.rune.foundations.trees.TreesModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.woodcutting.RelicTraits;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.MultiBreak;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.inventory.ItemStack;

/**
 * Starts the Timberfall felling and the Evoker's Hatchet fang line. The Relics themselves are registered by
 * {@link CoreItemsModule}; Motherroot and the Creaking Axe Traits live in {@code gameplay.woodcutting}.
 */
@AutoService(RuneModule.class)
public final class RelicsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                TriggersModule.class,
                TreesModule.class,
                BlockTrackingModule.class,
                CoreItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        TreeScan scan = ctx.get(TreeScan.class);
        MultiBreak multiBreak = new MultiBreak(ctx.get(Triggers.class));
        Predicate<ItemStack> isBroken = ctx.get(BrokenToolListener.class)::isBroken;
        ctx.listen(new TimberfallListener(items, loadout, tracker, scan, multiBreak, isBroken));
        var config = ctx.config();
        // A right-click on a block with a fang Trait must not strip a log, even on cooldown.
        ctx.get(Triggers.class).addClickUse((player, tool) -> items.of(tool).isPresent()
                && !isBroken.test(tool)
                && (Stacking.total(RelicTraits.FANG_LINE, loadout.sources(tool, player)) > 0
                        || Stacking.total(RelicTraits.FANG_WAVE, loadout.sources(tool, player)) > 0));
        SandwormListener sandworm = new SandwormListener(
                items,
                loadout,
                multiBreak,
                isBroken,
                (int) config.traitNumber("sandworm", "length", 16),
                config.traitNumber("sandworm", "cooldown_seconds", 20));
        ctx.listen(sandworm);
        ctx.get(Triggers.class).addClickUse(sandworm::hasTunnel);
        ctx.listen(new FangLineListener(
                ctx.plugin(),
                items,
                loadout,
                tracker,
                scan,
                multiBreak,
                isBroken,
                (int) config.traitNumber("evokers_hatchet", "range", 12),
                (int) config.traitNumber("evokers_hatchet", "tree_cap", 300),
                config.traitNumber("evokers_hatchet", "cooldown_seconds", 8)));
        ctx.listen(new FangWaveListener(
                ctx.plugin(),
                items,
                loadout,
                tracker,
                scan,
                multiBreak,
                isBroken,
                (int) config.traitNumber("worldfeller", "range", 16),
                config.traitNumber("worldfeller", "half_angle_degrees", 30),
                (int) config.traitNumber("worldfeller", "tree_cap", 300),
                (int) config.traitNumber("worldfeller", "max_blocks", 1500),
                config.traitNumber("worldfeller", "cooldown_seconds", 12)));
    }
}

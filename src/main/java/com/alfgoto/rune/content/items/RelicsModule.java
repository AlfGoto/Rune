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
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.EchoesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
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
                ActiveEffectsModule.class,
                TriggersModule.class,
                BlockBreakerModule.class,
                TreesModule.class,
                BlockTrackingModule.class,
                CoreItemsModule.class,
                EchoesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        BlockTracker tracker = ctx.get(BlockTracker.class);
        TreeScan scan = ctx.get(TreeScan.class);
        BlockBreaker multiBreak = ctx.get(BlockBreaker.class);
        Predicate<ItemStack> isBroken = ctx.get(BrokenToolListener.class)::isBroken;
        ctx.listen(new TimberfallListener(items, effects, tracker, scan, multiBreak));
        var config = ctx.config();
        // A right-click on a block with a fang Trait must not strip a log, even on cooldown.
        ctx.get(Triggers.class).addClickUse((player, tool) -> items.of(tool).isPresent()
                && !isBroken.test(tool)
                && (Stacking.total(RelicTraits.FANG_LINE, effects.tool(player)) > 0
                        || Stacking.total(RelicTraits.FANG_WAVE, effects.tool(player)) > 0));
        ctx.listen(new FangLineListener(
                ctx.plugin(),
                items,
                effects,
                ctx.get(CooldownService.class),
                tracker,
                scan,
                multiBreak,
                isBroken,
                (int) config.traitNumber("evokers_hatchet", "range"),
                (int) config.traitNumber("evokers_hatchet", "tree_cap"),
                config.traitNumber("evokers_hatchet", "cooldown_seconds"),
                ctx.get(Echoes.class)));
        ctx.listen(new FangWaveListener(
                ctx.plugin(),
                items,
                effects,
                ctx.get(CooldownService.class),
                tracker,
                scan,
                multiBreak,
                isBroken,
                (int) config.traitNumber("worldfeller", "range"),
                config.traitNumber("worldfeller", "half_angle_degrees"),
                (int) config.traitNumber("worldfeller", "tree_cap"),
                (int) config.traitNumber("worldfeller", "max_blocks"),
                config.traitNumber("worldfeller", "cooldown_seconds"),
                ctx.get(Echoes.class)));
    }
}

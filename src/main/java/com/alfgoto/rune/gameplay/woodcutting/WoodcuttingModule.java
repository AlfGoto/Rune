package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.config.RhythmConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.trees.TreesModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.ScaleRegistry;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.places.PlaceDetector;
import com.alfgoto.rune.gameplay.places.PlacesModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import org.bukkit.inventory.ItemStack;

/**
 * Woodcutting Runes that act on leaves and movement (Leaf Fall, Orchard, Canopy Stride, Replant) and Rhythm, the
 * Woodcutting armor mechanic: charges from Felled Trees, the {@code rhythm} Scale and the armor effects.
 */
@AutoService(RuneModule.class)
public final class WoodcuttingModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class, RunesModule.class, EffectsModule.class, TreesModule.class, PlacesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        ctx.listen(new LeafListener(items, loadout, ctx.get(BlockTracker.class), () -> ThreadLocalRandom.current().nextDouble()));
        ctx.listen(new CanopyListener(ctx.plugin(), items, loadout));
        Predicate<ItemStack> isBroken = ctx.get(BrokenToolListener.class)::isBroken;
        ctx.listen(new ReplantListener(ctx.plugin(), items, loadout));
        // Woodcutting Relic Traits that act on trees and mobs (traits.creaking_axe in config).
        ctx.listen(new RegrowListener(ctx.plugin(), items, loadout));
        double gazeRadius = ctx.config().traitNumber(RelicTraits.FREEZE_GAZERS, "radius", 24);
        double gazeDot = ctx.config().traitNumber(RelicTraits.FREEZE_GAZERS, "min_dot", 0.9);
        GazeFreezeTask gaze = new GazeFreezeTask(ctx.plugin(), items, loadout, isBroken, gazeRadius, gazeDot);
        ctx.listen(gaze);
        gaze.start();

        HeldAxe heldAxe = new HeldAxe(items, loadout, isBroken);
        int regenLevel = (int) ctx.config().traitNumber(RelicTraits.FOREST_GUARD, "regeneration_level", 2);
        int resistLevel = (int) ctx.config().traitNumber(RelicTraits.FOREST_GUARD, "resistance_level", 1);
        new ForestGuardListener(ctx.plugin(), heldAxe, ctx.get(PlaceDetector.class), regenLevel, resistLevel)
                .start();

        int repairReach = (int) ctx.config().traitNumber("elder_axe", "repair_reach", 8);
        new LeafRepairListener(ctx.plugin(), heldAxe, repairReach).start();

        RhythmConfig config = ctx.config().rhythm();
        Rhythm rhythm = ctx.provide(
                Rhythm.class, new Rhythm(config.maxCharges(), config.resetSeconds() * 1000L, System::currentTimeMillis));
        ctx.get(ScaleRegistry.class).register(new RhythmScale(rhythm));
        ctx.listen(new RhythmListener(ctx.plugin(), rhythm, loadout, config.resetSeconds()));
        ctx.listen(new RhythmArmorListener(ctx.plugin(), loadout));
    }
}

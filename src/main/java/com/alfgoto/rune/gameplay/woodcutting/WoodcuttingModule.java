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
 * Woodcutting Runes that act on leaves and movement (Leaf Fall, Orchard, Canopy Stride, Replant), the Trait
 * extras of the Birch, Spruce, Poplar and Jungle axes, and Rhythm, the Woodcutting armor mechanic: charges from
 * Felled Trees, the {@code rhythm} Scale and the armor effects.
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
        // Trait extras of the Birch, Spruce, Poplar and Jungle axes.
        int maxLeaves = (int) ctx.config().traitNumber(AxeTraits.FELLED_TREE_LEAF_FALL, "max_leaves", 600);
        int leafReach = (int) ctx.config().traitNumber(AxeTraits.FELLED_TREE_LEAF_FALL, "reach", 7);
        ctx.listen(new FelledTreeTraitListener(ctx.plugin(), items, loadout, maxLeaves, leafReach, () -> ThreadLocalRandom.current().nextDouble()));
        Predicate<ItemStack> isBroken = ctx.get(BrokenToolListener.class)::isBroken;
        PowderSnowListener powderSnow = new PowderSnowListener(ctx.plugin(), items, loadout, isBroken);
        powderSnow.start();
        ctx.listen(new ClimbListener(items, loadout, isBroken));
        ctx.listen(new StemFireResistanceListener(items, loadout, isBroken));
        ctx.listen(new EndermanListener(items, loadout, isBroken));
        ctx.listen(new ReplantListener(ctx.plugin(), items, loadout));
        // Woodcutting Relic Traits that act on trees and mobs (traits.creaking_axe in config).
        ctx.listen(new RegrowListener(ctx.plugin(), items, loadout));
        double gazeRadius = ctx.config().traitNumber(RelicTraits.FREEZE_GAZERS, "radius", 24);
        double gazeDot = ctx.config().traitNumber(RelicTraits.FREEZE_GAZERS, "min_dot", 0.9);
        GazeFreezeTask gaze = new GazeFreezeTask(ctx.plugin(), items, loadout, isBroken, gazeRadius, gazeDot);
        ctx.listen(gaze);
        gaze.start();

        // Trait extras of the Mangrove, Pale Oak and Chorus axes.
        HeldAxe heldAxe = new HeldAxe(items, loadout, isBroken);
        int nightVisionTicks =
                (int) Math.round(ctx.config().traitNumber("pale_oak_axe", "night_vision_seconds", 13) * 20);
        PaleGardenListener paleGarden = new PaleGardenListener(
                ctx.plugin(), heldAxe, ctx.get(PlaceDetector.class), nightVisionTicks);
        paleGarden.start();
        ctx.listen(paleGarden);
        int slowFallingTicks =
                (int) Math.round(ctx.config().traitNumber("chorus_axe", "slow_falling_seconds", 3) * 20);
        ChorusAxeListener chorus =
                new ChorusAxeListener(ctx.plugin(), heldAxe, ctx.get(PlaceDetector.class), slowFallingTicks);
        chorus.start();
        ctx.listen(chorus);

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

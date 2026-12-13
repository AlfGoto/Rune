package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.trees.TreesModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.places.PlaceDetector;
import com.alfgoto.rune.gameplay.places.PlacesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import org.bukkit.inventory.ItemStack;

/**
 * Woodcutting Runes that act on leaves and movement (Leaf Fall, Orchard, Canopy Stride, Replant) and the
 * Woodcutting Relic Traits.
 */
@AutoService(RuneModule.class)
public final class WoodcuttingModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class, RunesModule.class, ActiveEffectsModule.class, EffectsModule.class, TreesModule.class, PlacesModule.class,
                HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        Heartbeat heartbeat = ctx.get(Heartbeat.class);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        ctx.listen(new LeafListener(items, active, ctx.get(BlockTracker.class), () -> ThreadLocalRandom.current().nextDouble()));
        ctx.listen(new CanopyListener(ctx.plugin(), items, active));
        Predicate<ItemStack> isBroken = ctx.get(BrokenToolListener.class)::isBroken;
        ctx.listen(new ReplantListener(ctx.plugin(), items, active));
        // Woodcutting Relic Traits that act on trees and mobs (traits.creaking_axe in config).
        ctx.listen(new RegrowListener(ctx.plugin(), items, active));
        double gazeRadius = ctx.config().traitNumber(RelicTraits.FREEZE_GAZERS, "radius");
        double gazeDot = ctx.config().traitNumber(RelicTraits.FREEZE_GAZERS, "min_dot");
        GazeFreezeTask gaze = new GazeFreezeTask(ctx.plugin(), items, active, isBroken, gazeRadius, gazeDot);
        ctx.listen(gaze);
        gaze.start(heartbeat);

        HeldAxe heldAxe = new HeldAxe(items, active);
        int regenLevel = (int) ctx.config().traitNumber(RelicTraits.FOREST_GUARD, "regeneration_level");
        int resistLevel = (int) ctx.config().traitNumber(RelicTraits.FOREST_GUARD, "resistance_level");
        new ForestGuardListener(heldAxe, ctx.get(PlaceDetector.class), regenLevel, resistLevel)
                .start(heartbeat);

        int repairReach = (int) ctx.config().traitNumber("elder_axe", "repair_reach");
        new LeafRepairListener(heldAxe, repairReach).start(heartbeat);
    }
}

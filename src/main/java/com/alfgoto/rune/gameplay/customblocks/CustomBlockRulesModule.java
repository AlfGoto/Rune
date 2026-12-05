package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldInitEvent;

/**
 * The gameplay of Custom Blocks (ADR 0006): mining speed, drops, crops, placing, ore generation. Content fills
 * {@link CustomBlockRules} and {@link OreVeins}; this module reads them when they are used.
 */
@AutoService(RuneModule.class)
public final class CustomBlockRulesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(CustomBlocksModule.class, BlockTrackingModule.class, ItemsModule.class, JobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        CustomBlocks blocks = ctx.get(CustomBlocks.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        CustomBlockRules rules = ctx.provide(CustomBlockRules.class, new CustomBlockRules());
        CustomMiningListener mining = new CustomMiningListener(ctx.plugin(), blocks, rules, items);
        ctx.listen(mining);
        ctx.listen(new CustomDropsListener(
                blocks, rules, items, mining, (min, max) -> ThreadLocalRandom.current().nextInt(min, max + 1)));
        ctx.listen(new CustomCropListener(
                blocks,
                rules,
                ctx.get(BlockTracker.class),
                ctx.get(JobProgress.class),
                items,
                () -> ThreadLocalRandom.current().nextDouble()));
        ctx.listen(new CustomPlaceListener(ctx.plugin(), blocks, rules, items));
        // Ore generation: one populator per world, for the worlds already loaded and those loaded later.
        OreVeins veins = ctx.provide(OreVeins.class, new OreVeins(blocks));
        for (World world : ctx.plugin().getServer().getWorlds()) {
            try {
                world.getPopulators().add(veins);
            } catch (UnsupportedOperationException e) { // test servers (MockBukkit) have no world generation
                ctx.logger().warning("World '" + world.getName() + "' has no populators: no Custom ores there.");
            }
        }
        ctx.listen(new Listener() {
            @EventHandler
            public void onWorldInit(WorldInitEvent event) {
                if (!event.getWorld().getPopulators().contains(veins)) {
                    event.getWorld().getPopulators().add(veins);
                }
            }
        });
    }

    /**
     * Content calls this once its solids are registered: solids marked {@code ore} become ores for the sonars.
     */
    public static void registerOres(CustomBlocks blocks, CustomBlockRules rules) {
        for (SolidRules solid : rules.solids()) {
            if (solid.ore()) {
                blocks.find(solid.id()).filter(b -> b.isSolid()).ifPresent(b -> StoneFamily.addCustomOre(b.note()));
            }
        }
    }

    @Override
    public void disable() {
        StoneFamily.clearCustomOres();
    }
}

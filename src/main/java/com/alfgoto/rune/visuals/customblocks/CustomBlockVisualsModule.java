package com.alfgoto.rune.visuals.customblocks;

import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.customblocks.CustomBlockRulesModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.scheduler.BukkitTask;

/**
 * Custom crop sparkles (config {@code visuals.crop-sparkles}) and the action bar when a Custom crop refuses
 * something.
 */
@AutoService(RuneModule.class)
public final class CustomBlockVisualsModule implements RuneModule {

    private BukkitTask task;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(CustomBlocksModule.class, CustomBlockRulesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new CustomCropFeedback());
        ConfigurationSection config = ctx.plugin().getConfig();
        if (!config.getBoolean("visuals.crop-sparkles.enabled", true)) {
            return;
        }
        long interval = Math.max(1, config.getLong("visuals.crop-sparkles.interval-ticks", 20));
        CropSparkles sparkles = new CropSparkles(
                ctx.plugin().getServer(),
                ctx.get(CustomBlocks.class),
                (int) Math.clamp(config.getLong("visuals.crop-sparkles.chunk-radius", 2), 0, 8),
                (int) Math.clamp(config.getLong("visuals.crop-sparkles.max-per-player", 12), 0, 200),
                Math.clamp(config.getDouble("visuals.crop-sparkles.chance", 0.1), 0.0, 1.0));
        task = ctx.plugin().getServer().getScheduler().runTaskTimer(ctx.plugin(), sparkles, interval, interval);
    }

    @Override
    public void disable() {
        if (task != null) {
            task.cancel();
        }
    }
}

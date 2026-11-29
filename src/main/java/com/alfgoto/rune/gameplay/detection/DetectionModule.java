package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.MultiBreak;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.scheduler.BukkitTask;

/**
 * The Echo ping. Numbers come from config: runes.echo_ping (interval-seconds, radius, seconds). Bone and the
 * Ore Sense Rune use runes.ore_sense, read in visuals.reveal.
 */
@AutoService(RuneModule.class)
public final class DetectionModule implements RuneModule {

    private BukkitTask task;
    private BukkitTask sonarTask;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, TriggersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        DetectionSettings settings = settings(ctx.config(), ctx.logger());
        DetectionListener listener = new DetectionListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ToolLoadout.class),
                settings,
                ctx.get(BrokenToolListener.class)::isBroken);
        // Warden Pickaxe sonar: numbers in config traits.warden_pickaxe (radius is the Trait value, seconds here).
        SonarPing sonar = new SonarPing(
                ctx.get(ItemRegistry.class),
                ctx.get(ToolLoadout.class),
                ctx.get(BrokenToolListener.class)::isBroken,
                (int) ctx.config().traitNumber("warden_pickaxe", "seconds", 8));
        int sonarTicks = (int) Math.max(1, ctx.config().traitNumber("warden_pickaxe", "interval-seconds", 10)) * 20;
        sonarTask = ctx.plugin()
                .getServer()
                .getScheduler()
                .runTaskTimer(
                        ctx.plugin(),
                        () -> ctx.plugin().getServer().getOnlinePlayers().forEach(sonar::ping),
                        sonarTicks,
                        sonarTicks);
        // Worldheart: an ore ping on every ore mined, and the click that pulls the outlined ores (traits.worldheart).
        RevealedOres revealed = new RevealedOres(ctx.plugin().getServer()::getCurrentTick);
        ctx.listen(revealed);
        ctx.listen(new OrePing(
                ctx.get(ItemRegistry.class),
                ctx.get(ToolLoadout.class),
                (int) ctx.config().traitNumber("worldheart", "seconds", 8),
                (int) ctx.config().traitNumber("worldheart", "max-ores", 64)));
        BrokenToolListener brokenTools = ctx.get(BrokenToolListener.class);
        ItemRegistry itemRegistry = ctx.get(ItemRegistry.class);
        ToolLoadout toolLoadout = ctx.get(ToolLoadout.class);
        // The pull click is on cooldown or not, a right-click on a block must not strip a log with this tool.
        ctx.get(Triggers.class).addClickUse((player, tool) -> itemRegistry.of(tool).isPresent()
                && !brokenTools.isBroken(tool)
                && Stacking.total(OrePull.EFFECT_ID, toolLoadout.sources(tool, player)) > 0);
        ctx.listen(new OrePull(
                ctx.get(ItemRegistry.class),
                ctx.get(ToolLoadout.class),
                revealed,
                new MultiBreak(ctx.get(Triggers.class)),
                ctx.get(BrokenToolListener.class)::isBroken,
                ctx.config().traitNumber("worldheart", "cooldown-seconds", 5),
                (int) ctx.config().traitNumber("worldheart", "max-ores", 64)));
        task = ctx.plugin()
                .getServer()
                .getScheduler()
                .runTaskTimer(
                        ctx.plugin(),
                        () -> ctx.plugin().getServer().getOnlinePlayers().forEach(listener::ping),
                        settings.echoIntervalTicks(),
                        settings.echoIntervalTicks());
    }

    @Override
    public void disable() {
        if (task != null) {
            task.cancel();
        }
        if (sonarTask != null) {
            sonarTask.cancel();
        }
    }

    static DetectionSettings settings(RuneConfig config, Logger logger) {
        return new DetectionSettings(
                whole(config, logger, "radius", 12, DetectionSettings.MAX_RADIUS),
                whole(config, logger, "seconds", 5, 600) * 20,
                whole(config, logger, "interval-seconds", 10, 3600) * 20);
    }

    private static int whole(RuneConfig config, Logger logger, String key, int fallback, int max) {
        var value = config.runeNumber("echo_ping", key);
        if (value.isEmpty() || value.getAsDouble() < 1 || value.getAsDouble() > max
                || value.getAsDouble() != Math.rint(value.getAsDouble())) {
            logger.severe("Config 'runes.echo_ping." + key + "' must be a whole number from 1 to " + max
                    + ". Using default " + fallback + ".");
            return fallback;
        }
        return (int) value.getAsDouble();
    }
}

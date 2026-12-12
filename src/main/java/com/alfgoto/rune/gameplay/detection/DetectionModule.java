package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.drops.DropPipeline;
import com.alfgoto.rune.gameplay.drops.DropsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.scheduler.BukkitTask;

/**
 * Detection: the Warden Pickaxe sonar and the Worldheart ore ping and pull. Bone and the Ore Sense Rune use
 * runes.ore_sense, read in visuals.reveal.
 */
@AutoService(RuneModule.class)
public final class DetectionModule implements RuneModule {

    private BukkitTask sonarTask;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class, TriggersModule.class, BlockBreakerModule.class, DropsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        // Warden Pickaxe sonar: numbers in config traits.warden_pickaxe (radius is the Trait value, seconds here).
        SonarPing sonar = new SonarPing(
                ctx.get(ItemRegistry.class),
                ctx.get(ActiveEffects.class),
                ctx.get(BrokenToolListener.class)::isBroken,
                (int) ctx.config().traitNumber("warden_pickaxe", "seconds"));
        int sonarTicks = (int) Math.max(1, ctx.config().traitNumber("warden_pickaxe", "interval-seconds")) * 20;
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
                ctx.get(ActiveEffects.class),
                (int) ctx.config().traitNumber("worldheart", "seconds"),
                (int) ctx.config().traitNumber("worldheart", "max-ores")));
        BrokenToolListener brokenTools = ctx.get(BrokenToolListener.class);
        ItemRegistry itemRegistry = ctx.get(ItemRegistry.class);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        // The pull click is on cooldown or not, a right-click on a block must not strip a log with this tool.
        ctx.get(Triggers.class).addClickUse((player, tool) -> itemRegistry.of(tool).isPresent()
                && !brokenTools.isBroken(tool)
                && Stacking.total(OrePull.EFFECT_ID, active.tool(player)) > 0);
        ctx.listen(new OrePull(
                ctx.get(ItemRegistry.class),
                active,
                ctx.get(CooldownService.class),
                revealed,
                ctx.get(BlockBreaker.class),
                ctx.get(DropPipeline.class),
                ctx.get(BrokenToolListener.class)::isBroken,
                ctx.config().traitNumber("worldheart", "cooldown-seconds"),
                (int) ctx.config().traitNumber("worldheart", "max-ores")));
    }

    @Override
    public void disable() {
        if (sonarTask != null) {
            sonarTask.cancel();
        }
    }
}

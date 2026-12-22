package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * Auto-step (Agility, leggings, Uncommon): walks up blocks without jumping, off while sneaking. Done by
 * {@link AutoStep}. Numbers: config, "runes.auto_step" (value = step height in blocks).
 */
@AutoService(RuneModule.class)
public final class AutoStepModule implements RuneModule {

    /** Checks 10 times a second (sneaking is also handled at once, by its event). */
    private static final int PERIOD_TICKS = 2;

    private @Nullable Plugin plugin;
    private @Nullable AutoStep autoStep;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        boolean registered = RuneSpec.configured(ctx, AutoStep.ID)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.LEGGINGS))
                .job(AgilityJobModule.AGILITY)
                .register()
                .isPresent();
        if (!registered) {
            return;
        }
        plugin = ctx.plugin();
        AutoStep step = new AutoStep(ctx.get(ActiveEffects.class), new AttributeLayers(plugin));
        autoStep = step;
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> step.beat(player, player.isOnGround()));
        ctx.listen(new Listener() {
            // The step must be gone as soon as the player sneaks, or they walk over the edge.
            @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
            public void onSneak(PlayerToggleSneakEvent event) {
                step.apply(event.getPlayer(), event.isSneaking());
            }

            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                step.clear(event.getPlayer());
            }
        });
    }

    @Override
    public void disable() {
        if (autoStep == null || plugin == null) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            autoStep.clear(player);
        }
    }
}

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
import org.bukkit.plugin.Plugin;

/**
 * The Moon Jump Rune: Rare, boots, done by {@link MoonJump}. Numbers: config, "runes.moon_jump" (value = percent of
 * gravity taken away).
 */
@AutoService(RuneModule.class)
public final class MoonJumpModule implements RuneModule {

    /** Checks 10 times a second, so sneaking answers at once. */
    private static final int PERIOD_TICKS = 2;

    private Plugin plugin;
    private MoonJump moonJump;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, MoonJump.ID)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.BOOTS))
                .job(AgilityJobModule.AGILITY)
                .register();
        if (registered.isEmpty()) {
            return;
        }
        plugin = ctx.plugin();
        moonJump = new MoonJump(ctx.get(ActiveEffects.class), new AttributeLayers(plugin));
        ctx.listen(moonJump);
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> moonJump.apply(player));
    }

    @Override
    public void disable() {
        if (moonJump == null) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            moonJump.clear(player);
        }
    }
}

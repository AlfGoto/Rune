package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.playerrunes.Launches;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Provides {@link GlideSpeed}: speed bonuses also make a player glide faster. Config: {@code agility.glide}. */
@AutoService(RuneModule.class)
public final class GlideSpeedModule implements RuneModule {

    private Plugin plugin;
    private GlideSpeed glide;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(HeartbeatModule.class, PlayerRunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        plugin = ctx.plugin();
        double rocketSpeed = plugin.getConfig().getDouble("agility.glide.rocket-speed");
        glide = ctx.provide(
                GlideSpeed.class,
                new GlideSpeed(new AttributeLayers(plugin), rocketSpeed, ctx.get(Launches.class)));
        ctx.listen(glide);
        // Every tick: a rocket needs its velocity each tick, and gravity must be normal as soon as the wings close.
        ctx.get(Heartbeat.class).every(1, (player, effects) -> glide.tick(player));
    }

    @Override
    public void disable() {
        if (glide == null) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            glide.clear(player);
        }
    }
}

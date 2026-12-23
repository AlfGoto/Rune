package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.foundations.displays.PrivateDisplaysModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.playerrunes.WallHolds;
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
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The Wall Climb Rune: Legendary, chestplate, passive, no Rank, done by {@link WallClimb}. Numbers: config,
 * "runes.wall_climb".
 */
@AutoService(RuneModule.class)
public final class WallClimbModule implements RuneModule {

    private Plugin plugin;
    private WallClimb wallClimb;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                PrivateDisplaysModule.class,
                PlayerRunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, WallClimb.ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.CHESTPLATE))
                .job(AgilityJobModule.AGILITY)
                .require(WallClimb.Numbers.KEYS)
                .register();
        if (registered.isEmpty()) {
            return;
        }
        plugin = ctx.plugin();
        ActiveEffects active = ctx.get(ActiveEffects.class);
        var numbers = WallClimb.Numbers.read(
                key -> ctx.config().runeNumber(WallClimb.ID, key).orElseThrow());
        wallClimb = new WallClimb(
                player -> active.total(player, WallClimb.ID) > 0,
                ctx.get(PrivateDisplays.class),
                ctx.get(WallHolds.class),
                WallClimb.Senses.of(numbers.reach()),
                Material.VINE.createBlockData(),
                numbers);
        ctx.listen(wallClimb);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> wallClimb.tick(player));
    }

    @Override
    public void disable() {
        if (wallClimb == null) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            wallClimb.release(player);
        }
    }
}

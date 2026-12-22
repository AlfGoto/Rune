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
 * The movement armor Runes (D18): Soul Speed (boots, Uncommon), Depth Strider (boots, Rare) and Swift Sneak
 * (leggings, Rare). Done by {@link MovementRunes} (attribute layers). Numbers: config, "runes.soul_speed",
 * "runes.depth_strider", "runes.swift_sneak" (value = percent).
 */
@AutoService(RuneModule.class)
public final class MovementRunesModule implements RuneModule {

    /** Checks 10 times a second. */
    private static final int PERIOD_TICKS = 2;

    private Plugin plugin;
    private MovementRunes movement;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, MovementRunes.SOUL_SPEED)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.BOOTS))
                .job(AgilityJobModule.AGILITY)
                .register();
        RuneSpec.configured(ctx, MovementRunes.DEPTH_STRIDER)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.BOOTS))
                .job(AgilityJobModule.AGILITY)
                .register();
        RuneSpec.configured(ctx, MovementRunes.SWIFT_SNEAK)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.LEGGINGS))
                .job(AgilityJobModule.AGILITY)
                .register();
        plugin = ctx.plugin();
        movement = new MovementRunes(ctx.get(ActiveEffects.class), new AttributeLayers(plugin));
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> movement.apply(player));
    }

    @Override
    public void disable() {
        if (movement == null) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            movement.clear(player);
        }
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;

/**
 * Allay Guardian (docs/allay.md, D35), Epic, player or armor. Every {@code interval-ticks} the Allay zaps the
 * {@code Rank} nearest hostile mobs within {@code radius} blocks of it, {@code damage} each, as the player.
 * Targets come from {@link ZapTargets}; the arc is the {@code allay_guardian} preset. Numbers: config
 * {@code runes.allay_guardian}.
 */
@AutoService(RuneModule.class)
public final class AllayGuardianModule implements RuneModule {

    static final String ID = "allay_guardian";
    /** Heartbeat phase: keeps the Guardian off the tick of other 30-tick work. */
    private static final int PHASE = 10;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, AllayModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var interval = config.runeNumber(ID, "interval-ticks");
        var radius = config.runeNumber(ID, "radius");
        var damage = config.runeNumber(ID, "damage");
        Set<Fit> fits = EnumSet.of(Fit.PLAYER, Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS);
        var registered = RuneSpec.configured(ctx, ID)
                .model(ID)
                .rarity(Rarity.EPIC)
                .fits(fits)
                .look(RuneLook.ALLAY)
                .require("interval-ticks", "radius", "damage")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        AllayService allay = ctx.get(AllayService.class);
        allay.registerHeld(ID, Material.IRON_SWORD);
        double reach = radius.getAsDouble();
        double hit = damage.getAsDouble();
        int beat = (int) interval.getAsDouble();
        Map<UUID, Double> waits = new HashMap<>();
        // One check per tick: the wait runs down faster with Feral Allay (x2 / x3 / x4).
        ctx.get(Heartbeat.class).every(1, PHASE, (player, effects) -> {
            double left = waits.getOrDefault(player.getUniqueId(), (double) beat) - allay.speedFactorOf(player);
            if (left > 0) {
                waits.put(player.getUniqueId(), left);
                return;
            }
            waits.put(player.getUniqueId(), left + beat);
            var found = allay.allayOf(player);
            if (found.isEmpty()) {
                return;
            }
            Location from = found.get().getLocation().add(0, 0.5, 0);
            // Zap does not add up: one volley per copy (player socket, each armor piece), each with its own Rank.
            for (var source : effects.sources(player)) {
                if (!ID.equals(source.effectId())) {
                    continue;
                }
                int volley = (int) source.value();
                for (LivingEntity target : ZapTargets.hostilesNear(from, reach, volley)) {
                    // The arc: the preset draws a line from the Allay to the block of the target.
                    EffectUsedEvent.fire(player, ID, from, List.of(target.getLocation().getBlock()), reach);
                    // A zap, like the Zap Rune: not a melee hit, so the held weapon's Runes never add to it.
                    target.damage(
                            hit,
                            DamageSource.builder(DamageType.LIGHTNING_BOLT)
                                    .withCausingEntity(player)
                                    .withDirectEntity(player)
                                    .build());
                }
            }
        });
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.CooldownService;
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
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * Feral Allay (docs/cursed-runes.md), Cursed, player or armor. Alone it works: every {@code interval-seconds} the
 * Allay flies to the nearest hostile mob and bites it. It makes every other Allay Rune faster
 * ({@link AllayService#speedFactor}): x2 / x3 / x4 flight and cooldowns. After each Allay action there is a
 * {@code bite-chance} that it bites its player: 1 / 2 / 3 hearts, never deadly ({@link FeralAllayRules}).
 * Numbers: config {@code runes.allay_feral}. Decisions: docs/cursed-runes/feral-allay.md.
 */
@AutoService(RuneModule.class)
public final class FeralAllayModule implements RuneModule {

    static final String ID = "allay_feral";
    /** Look of the bite on a mob and on the player: red eyes, dark particles ({@code FeralAllayLook}). */
    static final String BITE_LOOK = "allay_feral";

    private static final int CHECK_TICKS = 4;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                AllayModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var speed = config.runeNumber(ID, "speed");
        var speedPerRank = config.runeNumber(ID, "speed-per-rank");
        var hearts = config.runeNumber(ID, "bite-hearts");
        var heartsPerRank = config.runeNumber(ID, "bite-hearts-per-rank");
        var chance = config.runeNumber(ID, "bite-chance");
        var interval = config.runeNumber(ID, "interval-seconds");
        var radius = config.runeNumber(ID, "radius");
        var damage = config.runeNumber(ID, "damage");
        Set<Fit> fits = EnumSet.of(Fit.PLAYER, Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS);
        var registered = RuneSpec.configured(ctx, ID)
                .model(ID)
                .rarity(Rarity.CURSED)
                .fits(fits)
                .look(RuneLook.ALLAY)
                .require("speed", "speed-per-rank", "bite-hearts", "bite-hearts-per-rank", "bite-chance",
                        "interval-seconds", "radius", "damage")
                .describe("speed", rank ->
                        FeralAllayRules.speedFactor(rank, speed.getAsDouble(), speedPerRank.getAsDouble()))
                .describe("hearts", rank -> hearts.getAsDouble() + heartsPerRank.getAsDouble() * (rank - 1))
                .describe("chance", rank -> chance.getAsDouble() * 100)
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ActiveEffects active = ctx.get(ActiveEffects.class);
        AllayService allay = ctx.get(AllayService.class);
        CooldownService cooldowns = ctx.get(CooldownService.class);
        allay.registerHeld(ID, Material.IRON_SWORD);
        allay.speedFactor(player -> FeralAllayRules.speedFactor(
                rank(active, player), speed.getAsDouble(), speedPerRank.getAsDouble()));
        // After any Allay action: a chance that it bites its player.
        allay.afterAction(player -> {
            int rank = rank(active, player);
            if (rank > 0 && FeralAllayRules.bites(ThreadLocalRandom.current().nextDouble(), chance.getAsDouble())) {
                bitePlayer(player,
                        FeralAllayRules.biteOnPlayer(rank, hearts.getAsDouble(), heartsPerRank.getAsDouble()));
            }
        });
        // Alone: the Allay flies to the nearest hostile mob and bites it.
        ctx.get(Heartbeat.class).every(CHECK_TICKS, 3, (player, effects) -> {
            int rank = rank(active, player);
            if (rank <= 0 || cooldowns.remaining(player.getUniqueId(), ID) > 0 || allay.busy(player)) {
                return;
            }
            if (allay.allayOf(player).isEmpty()) {
                return;
            }
            List<LivingEntity> targets = ZapTargets.hostilesNear(player.getLocation(), radius.getAsDouble(), 1);
            if (targets.isEmpty()) {
                return;
            }
            LivingEntity target = targets.get(0);
            Location spot = target.getLocation().add(0, target.getHeight() / 2, 0);
            if (allay.send(player, spot, Material.IRON_SWORD, () -> bite(player, target, damage.getAsDouble()))) {
                cooldowns.start(player, ID, allay.faster(player, interval.getAsDouble()));
            }
        });
    }

    private static int rank(ActiveEffects active, Player player) {
        return (int) Math.round(active.total(player, ID));
    }

    private static void bite(Player player, LivingEntity target, double damage) {
        if (!target.isValid() || target.isDead()) {
            return;
        }
        EffectUsedEvent.fire(player, BITE_LOOK, target.getLocation().add(0, target.getHeight() / 2, 0), List.of(), 0);
        // A bite, like a zap: not a melee hit, so the held weapon's Runes never add to it.
        target.damage(
                damage,
                DamageSource.builder(DamageType.MOB_ATTACK)
                        .withCausingEntity(player)
                        .withDirectEntity(player)
                        .build());
    }

    private static void bitePlayer(Player player, double bite) {
        double hurt = FeralAllayRules.neverDeadly(bite, player.getHealth());
        if (hurt <= 0 || player.isDead()) {
            return;
        }
        EffectUsedEvent.fire(player, BITE_LOOK, player.getLocation().add(0, 1, 0), List.of(), 0);
        // Health is set directly: armor and effects never turn a bite into a kill.
        player.setHealth(player.getHealth() - hurt);
        player.playHurtAnimation(0);
    }
}

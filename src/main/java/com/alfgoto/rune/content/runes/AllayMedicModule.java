package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Allay Medic (docs/jobs/combat-archery.md, Q18/Q32), Rare, player. When the player is not at full health and the
 * Rank's cooldown is over, the Allay throws Instant Health I at them (2 hearts). Rank = cooldown (5 / 4 / 3 / 2 s).
 * The throw is shown by the {@code allay_medic} preset; the heal is the vanilla Instant Health I effect on the
 * player only (never other mobs or players). Numbers: config {@code runes.allay_medic}.
 */
@AutoService(RuneModule.class)
public final class AllayMedicModule implements RuneModule {

    static final String ID = "allay_medic";

    /** How often the beat checks health and cooldown (4 ticks = 0.2 s). */
    private static final int CHECK_TICKS = 4;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, AllayModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var interval = config.runeNumber(ID, "interval-seconds");
        var step = config.runeNumber(ID, "interval-step-seconds");
        var min = config.runeNumber(ID, "min-interval-seconds");
        var registered = RuneSpec.configured(ctx, ID)
                .model(ID)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.PLAYER))
                .look(RuneLook.ALLAY)
                .require("interval-seconds", "interval-step-seconds", "min-interval-seconds")
                .describe("seconds", rank -> AllayTrips.intervalSeconds(
                        rank, interval.getAsDouble(), step.getAsDouble(), min.getAsDouble()))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        double base = interval.getAsDouble();
        double stepSeconds = step.getAsDouble();
        double minSeconds = min.getAsDouble();
        CooldownService cooldowns = ctx.get(CooldownService.class);
        AllayService allay = ctx.get(AllayService.class);
        allay.registerHeld(ID, Material.SPLASH_POTION);
        ctx.get(Heartbeat.class).every(CHECK_TICKS, 2, (player, effects) -> {
            int rank = (int) Stacking.total(ID, effects.sources(player));
            if (rank <= 0 || !isHurt(player) || cooldowns.remaining(player.getUniqueId(), ID) > 0) {
                return;
            }
            var found = allay.allayOf(player);
            if (found.isEmpty()) {
                return;
            }
            cooldowns.start(player, ID, allay.faster(player,
                    AllayTrips.intervalSeconds(rank, base, stepSeconds, minSeconds)));
            player.addPotionEffect(new PotionEffect(PotionEffectType.INSTANT_HEALTH, 1, 0));
            EffectUsedEvent.fire(
                    player,
                    ID,
                    found.get().getLocation().add(0, 0.5, 0),
                    List.of(player.getLocation().getBlock()),
                    0);
        });
    }

    private static boolean isHurt(Player player) {
        var max = player.getAttribute(Attribute.MAX_HEALTH);
        return !player.isDead() && max != null && needsHealing(player.getHealth(), max.getValue());
    }

    /** True when {@code health} is below {@code maxHealth}. */
    static boolean needsHealing(double health, double maxHealth) {
        return health > 0 && health < maxHealth;
    }
}

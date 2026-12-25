package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.curses.BerserkCurse;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.PlayerDamage;
import com.alfgoto.rune.gameplay.weapons.PlayerDamageModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRegainHealthEvent;

/** The Berserk Rune: Cursed, on the player, done by {@link BerserkCurse}. Numbers: config, "runes.berserk". */
@AutoService(RuneModule.class)
public final class BerserkRuneModule implements RuneModule {

    static final String ID = "berserk";

    /** The module checks every 2 ticks if a beat of the pulse is due. */
    private static final int PERIOD_TICKS = 2;

    /** Ticks between two beats at full health and at the last heart. */
    private static final int SLOW_BEAT = 50;

    private static final int FAST_BEAT = 8;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                PlayerDamageModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.PLAYER))
                .valueIsRank(3)
                .require("damage", "damage-per-rank", "heal-cut", "heal-cut-per-rank")
                .describe("damage", rank -> numbers(ctx).damageAt(rank))
                .describe("heal", rank -> numbers(ctx).healCutAt(rank))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        BerserkCurse.Numbers numbers = numbers(ctx);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        ctx.get(PlayerDamage.class).add(player -> {
            int rank = rank(active, player);
            return rank < 1 ? 0 : BerserkCurse.damagePercent(numbers.damageAt(rank), BerserkCurse.missing(player));
        });
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> pulse(active, player));
        ctx.listen(new Healing(active, numbers));
    }

    private static void pulse(ActiveEffects active, Player player) {
        if (rank(active, player) < 1 || player.isDead()) {
            return;
        }
        int beat = (int) Math.round(SLOW_BEAT - (SLOW_BEAT - FAST_BEAT) * BerserkCurse.missing(player));
        if (player.getTicksLived() % Math.max(PERIOD_TICKS, beat) < PERIOD_TICKS) {
            EffectUsedEvent.fire(player, ID, player.getLocation().add(0, 1, 0), List.of(), 0);
        }
    }

    private static int rank(ActiveEffects active, Player player) {
        return (int) Math.round(active.total(player, ID));
    }

    private static BerserkCurse.Numbers numbers(RuneContext ctx) {
        var config = ctx.config();
        return new BerserkCurse.Numbers(
                config.runeNumber(ID, "damage").orElse(0),
                config.runeNumber(ID, "damage-per-rank").orElse(0),
                config.runeNumber(ID, "heal-cut").orElse(0),
                config.runeNumber(ID, "heal-cut-per-rank").orElse(0));
    }

    /** Food never heals; the rest heals less by Rank. */
    private static final class Healing implements Listener {

        private final ActiveEffects active;
        private final BerserkCurse.Numbers numbers;

        Healing(ActiveEffects active, BerserkCurse.Numbers numbers) {
            this.active = active;
            this.numbers = numbers;
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onRegain(EntityRegainHealthEvent event) {
            if (!(event.getEntity() instanceof Player player)) {
                return;
            }
            int rank = rank(active, player);
            if (rank < 1) {
                return;
            }
            if (BerserkCurse.isFood(event.getRegainReason())) {
                event.setCancelled(true);
                return;
            }
            event.setAmount(BerserkCurse.healed(event.getAmount(), numbers.healCutAt(rank)));
        }
    }
}

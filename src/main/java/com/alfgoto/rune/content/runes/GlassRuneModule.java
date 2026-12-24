package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.curses.GlassCurse;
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
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.plugin.Plugin;

/** The Glass Rune: Cursed, on the player, done by {@link GlassCurse}. Numbers: config, "runes.glass". */
@AutoService(RuneModule.class)
public final class GlassRuneModule implements RuneModule {

    static final String ID = "glass";

    /** Looks: a hit of a Glass player, and a Glass player who gets hurt ({@code visuals.feedback.GlassLook}). */
    static final String HIT_LOOK = "glass";

    static final String HURT_LOOK = "glass_hurt";

    /** Max health is set again this often (the other layers of max health change). */
    private static final int PERIOD_TICKS = 2;

    private Plugin plugin;
    private GlassCurse curse;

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
                .require("damage", "damage-per-rank", "health-cut", "health-cut-per-rank")
                .describe("damage", rank -> numbers(ctx).damageAt(rank))
                .describe("health", rank -> numbers(ctx).healthCutAt(rank))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        GlassCurse.Numbers numbers = numbers(ctx);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        plugin = ctx.plugin();
        curse = new GlassCurse(new AttributeLayers(plugin));
        ctx.get(PlayerDamage.class).add(player -> numbers.damageAt(rank(active, player)));
        ctx.get(Heartbeat.class)
                .every(PERIOD_TICKS, (player, e) -> curse.apply(player, numbers.healthCutAt(rank(active, player))));
        ctx.listen(new Looks(active));
    }

    @Override
    public void disable() {
        if (curse != null) {
            plugin.getServer().getOnlinePlayers().forEach(curse::clear);
        }
    }

    private static int rank(ActiveEffects active, Player player) {
        return (int) Math.round(active.total(player, ID));
    }

    private static GlassCurse.Numbers numbers(RuneContext ctx) {
        var config = ctx.config();
        return new GlassCurse.Numbers(
                config.runeNumber(ID, "damage").orElse(0),
                config.runeNumber(ID, "damage-per-rank").orElse(0),
                config.runeNumber(ID, "health-cut").orElse(0),
                config.runeNumber(ID, "health-cut-per-rank").orElse(0));
    }

    /** Glass cracks: on the mob a Glass player hits, and on the Glass player who gets hurt. */
    private static final class Looks implements Listener {

        private final ActiveEffects active;

        Looks(ActiveEffects active) {
            this.active = active;
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onHit(EntityDamageByEntityEvent event) {
            Player player = PlayerDamage.attacker(event);
            if (player != null && rank(active, player) > 0) {
                EffectUsedEvent.fire(player, HIT_LOOK, event.getEntity().getLocation().add(0, 1, 0), List.of(), 0);
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onHurt(EntityDamageEvent event) {
            if (event.getEntity() instanceof Player player && rank(active, player) > 0) {
                EffectUsedEvent.fire(player, HURT_LOOK, player.getLocation().add(0, 1, 0), List.of(), 0);
            }
        }
    }
}

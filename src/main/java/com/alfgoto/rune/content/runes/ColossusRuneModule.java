package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.curses.ColossusCurse;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.playerrunes.AttributeRunes;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

/** The Colossus Rune: Cursed, on the player, done by {@link ColossusCurse}. Numbers: config, "runes.colossus". */
@AutoService(RuneModule.class)
public final class ColossusRuneModule implements RuneModule {

    static final String ID = "colossus";

    static final String STEP_LOOK = "colossus_step";

    private static final int PERIOD_TICKS = 2;

    private Plugin plugin;
    private ColossusCurse curse;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                PlayerRunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.PLAYER))
                .valueIsRank(3)
                .require("hearts", "hearts-per-rank", "size", "size-per-rank", "speed-cut", "speed-cut-per-rank")
                .describe("hearts", rank -> numbers(ctx).heartsAt(rank))
                .describe("size", rank -> numbers(ctx).sizeAt(rank))
                .describe("speed", rank -> numbers(ctx).speedCutAt(rank))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ColossusCurse.Numbers numbers = numbers(ctx);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        plugin = ctx.plugin();
        curse = new ColossusCurse(new AttributeLayers(plugin));
        // The size is one more part of the Growth / Shrink sum: same limits.
        ctx.get(AttributeRunes.class).addScaleBonus(player -> numbers.sizeAt(rank(active, player)) / 100);
        double stride = ctx.config().runeNumber(ID, "step-distance").orElse(2);
        double range = ctx.config().runeNumber(ID, "step-range").orElse(24);
        Steps steps = new Steps(stride * stride, range);
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> {
            int rank = rank(active, player);
            curse.apply(player, numbers, rank);
            steps.tick(player, rank > 0);
        });
        ctx.listen(steps);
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

    private static ColossusCurse.Numbers numbers(RuneContext ctx) {
        var config = ctx.config();
        return new ColossusCurse.Numbers(
                config.runeNumber(ID, "hearts").orElse(0),
                config.runeNumber(ID, "hearts-per-rank").orElse(0),
                config.runeNumber(ID, "size").orElse(0),
                config.runeNumber(ID, "size-per-rank").orElse(0),
                config.runeNumber(ID, "speed-cut").orElse(0),
                config.runeNumber(ID, "speed-cut-per-rank").orElse(0));
    }

    /** Heavy footsteps: one every {@code stride} blocks walked on the ground. */
    static final class Steps implements Listener {

        private final double strideSquared;
        private final double range;
        private final Map<UUID, Location> last = new HashMap<>();

        Steps(double strideSquared, double range) {
            this.strideSquared = strideSquared;
            this.range = range;
        }

        void tick(Player player, boolean colossus) {
            if (!colossus || !player.isOnGround() || player.isSneaking()) {
                last.remove(player.getUniqueId());
                return;
            }
            Location now = player.getLocation();
            Location before = last.putIfAbsent(player.getUniqueId(), now);
            if (before == null || before.getWorld() != now.getWorld()) {
                last.put(player.getUniqueId(), now);
                return;
            }
            if (before.distanceSquared(now) >= strideSquared) {
                last.put(player.getUniqueId(), now);
                EffectUsedEvent.fire(player, STEP_LOOK, now, List.of(), range);
            }
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            last.remove(event.getPlayer().getUniqueId());
        }
    }
}

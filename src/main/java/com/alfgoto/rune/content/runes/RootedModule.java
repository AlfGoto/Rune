package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Rooted, a Cursed Rune for weapons and tools (docs/cursed-runes.md): standing still, more Attack Speed and mining
 * speed; moving, a curse that takes a part of both.
 */
@AutoService(RuneModule.class)
public final class RootedModule implements RuneModule, Listener {

    static final String ID = "rooted";

    /** How often the position is read, and how often the roots are drawn (in ticks). */
    private static final int SAMPLE_TICKS = 2;

    private static final int LOOK_TICKS = 10;

    private Stillness stillness;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                SpeedModule.class,
                WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double base = config.runeNumber(ID, "base").orElseThrow();
        double perRank = config.runeNumber(ID, "per-rank").orElseThrow();
        double priceRatio = config.runeNumber(ID, "price-ratio").orElseThrow();
        stillness = new Stillness(Math.round(config.runeNumber(ID, "still-seconds").orElseThrow() * 20));
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE, Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE))
                .require("price-ratio", "still-seconds")
                .describe("price", rank -> priceRatio * (base + (rank - 1) * perRank))
                .register();

        ActiveEffects active = ctx.get(ActiveEffects.class);
        active.addLive((player, installed) -> {
            double power = Stacking.total(ID, installed);
            if (power <= 0) {
                return List.of();
            }
            if (stillness.isStill(player)) {
                return List.of(new Stacking.Source(AttackSpeed.EFFECT, power));
            }
            double price = power * priceRatio;
            return List.of(
                    new Stacking.Source(AttackSpeed.CURSE, price), new Stacking.Source(SpeedBonuses.CURSE, price));
        });
        SpeedBonuses speed = ctx.get(SpeedBonuses.class);
        speed.registerByValue(ID, (player, block, value) -> stillness.isStill(player) ? value : 0);

        Heartbeat heartbeat = ctx.get(Heartbeat.class);
        heartbeat.every(SAMPLE_TICKS, (player, effects) -> {
            if (stillness.sample(player, SAMPLE_TICKS)) {
                speed.refresh(player);
            }
        });
        heartbeat.every(LOOK_TICKS, (player, effects) -> {
            if (stillness.isStill(player) && Stacking.total(ID, effects.tool(player)) > 0) {
                EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
            }
        });
        ctx.listen(this);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stillness.forget(event.getPlayer());
    }
}

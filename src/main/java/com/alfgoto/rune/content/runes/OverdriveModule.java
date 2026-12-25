package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;

/**
 * Overdrive, a Cursed Rune for tools (docs/cursed-runes.md): mining speed +100 / +200 / +300%, but each block mined
 * makes you hungry (x1 / x2 / x3). A block an area effect broke costs a quarter. With an empty food bar the bonus
 * stops. The speed goes through {@link SpeedBonuses} (a curse malus still applies last and multiplies).
 */
@AutoService(RuneModule.class)
public final class OverdriveModule implements RuneModule, Listener {

    static final String ID = "overdrive";

    private double base;
    private double exhaustion;
    private double areaShare;
    private ActiveEffects active;
    private SpeedBonuses speed;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, SpeedModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        base = config.runeNumber(ID, "base").orElseThrow();
        double perRank = config.runeNumber(ID, "per-rank").orElseThrow();
        exhaustion = config.runeNumber(ID, "exhaustion").orElseThrow();
        areaShare = config.runeNumber(ID, "area-share").orElseThrow();
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE))
                .require("exhaustion", "area-share")
                .describe("price", rank -> (base + (rank - 1) * perRank) / base)
                .register();

        active = ctx.get(ActiveEffects.class);
        speed = ctx.get(SpeedBonuses.class);
        speed.registerByValue(ID, (player, block, value) -> player.getFoodLevel() > 0 ? value : 0);
        ctx.listen(this);
    }

    /** The exhaustion one block costs the player: x1 / x2 / x3 by Rank, a quarter when an area effect broke it. */
    double cost(double power, BreakCause cause) {
        double price = power / base * exhaustion;
        return cause.byEffect() ? price * areaShare : price;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(RuneBlockBreakEvent event) {
        BreakCause cause = event.cause();
        if (cause.byAllay() || cause == BreakCause.HAND) {
            return;
        }
        Player player = event.player();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        double power = Stacking.total(ID, active.tool(player));
        if (power <= 0) {
            return;
        }
        player.setExhaustion((float) (player.getExhaustion() + cost(power, cause)));
        if (cause == BreakCause.TOOL) {
            EffectUsedEvent.fire(player, ID, event.block().getLocation().add(0.5, 0.5, 0.5), List.of(), power / base);
        }
    }

    /** The bonus follows the food bar: when it empties or fills, the block being mined is sped up again. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player
                && (event.getFoodLevel() <= 0 || player.getFoodLevel() <= 0)) {
            speed.refresh(player);
        }
    }
}

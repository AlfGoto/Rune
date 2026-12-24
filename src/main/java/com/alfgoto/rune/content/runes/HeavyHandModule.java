package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.PlayerDamage;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Heavy Hand, a Cursed Rune for sword-like weapons (docs/cursed-runes.md): damage % up (it multiplies, see
 * {@code WeaponDamage.EFFECT_IDS}), Attack Speed down by a curse that is applied last and multiplies
 * ({@code AttackSpeed.CURSE}). Numbers: config, "runes.heavy_hand".
 */
@AutoService(RuneModule.class)
public final class HeavyHandModule implements RuneModule {

    static final String ID = "heavy_hand";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double base = config.runeNumber(ID, "base").orElseThrow();
        double perRank = config.runeNumber(ID, "per-rank").orElseThrow();
        double priceBase = config.runeNumber(ID, "price-base").orElseThrow();
        double pricePerRank = config.runeNumber(ID, "price-per-rank").orElseThrow();
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.SWORD_LIKE))
                .describe("price", rank -> priceBase + (rank - 1) * pricePerRank)
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ActiveEffects active = ctx.get(ActiveEffects.class);
        // The price is the Rune's own curse: it follows the Rank by the same steps as the damage.
        active.addLive((player, item, installed) -> {
            double power = Stacking.total(ID, installed);
            if (power <= 0) {
                return List.of();
            }
            double rank = perRank > 0 ? Math.max(1, Math.round((power - base) / perRank) + 1) : 1;
            return List.of(new Stacking.Source(AttackSpeed.CURSE, priceBase + (rank - 1) * pricePerRank));
        });
        ctx.listen(new Look(active));
    }

    /** A hit of a Heavy Hand weapon: a low thud and dust on the mob ({@code visuals.feedback.HeavyHandLook}). */
    private static final class Look implements Listener {

        private final ActiveEffects active;

        Look(ActiveEffects active) {
            this.active = active;
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onHit(EntityDamageByEntityEvent event) {
            Player player = PlayerDamage.attacker(event);
            if (player != null && Stacking.total(ID, active.tool(player)) > 0) {
                EffectUsedEvent.fire(player, ID, event.getEntity().getLocation().add(0, 0.5, 0), List.of(), 0);
            }
        }
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CombatJobsModule;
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
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.SwingStrength;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Veinstrike (docs/jobs/combat-archery/veinstrike.md): Legendary, sword-like, Max Rank 3. The value is the most mobs a
 * hit reaches, the first included (4 / 8 / 16). The work is in {@link VeinstrikeListener}. Numbers: config
 * {@code runes.veinstrike}.
 */
@AutoService(RuneModule.class)
public final class VeinstrikeModule implements RuneModule {

    static final String ID = "veinstrike";

    /** The vein reaches the next ring of mobs after this many ticks. The look's sparks fly for as long. */
    public static final int RING_TICKS = 2;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                HeartbeatModule.class,
                ActiveEffectsModule.class,
                WeaponsModule.class,
                CombatJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.SWORD_LIKE))
                .job(CombatJobsModule.COMBAT)
                .ratio()
                .require("link-range", "full-swing", "max-hits-per-tick", "max-wait-ticks")
                .register()
                .isPresent();
        if (!registered) {
            return;
        }
        var config = ctx.config();
        VeinstrikeListener listener = new VeinstrikeListener(
                ctx.get(WeaponCopies.class),
                ctx.get(SwingStrength.class),
                ctx.get(ShotWeapon.class),
                ctx.get(ToolLoadout.class),
                new VeinstrikeListener.Numbers(
                        config.runeNumber(ID, "link-range").orElseThrow(),
                        config.runeNumber(ID, "full-swing").orElseThrow(),
                        (int) config.runeNumber(ID, "max-hits-per-tick").orElseThrow(),
                        (int) config.runeNumber(ID, "max-wait-ticks").orElseThrow()));
        ctx.listen(listener);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> listener.beat(player));
    }
}

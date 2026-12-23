package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.configuration.file.FileConfiguration;

/** Thrown Rune tridents: Loyalty and the way back ({@link ThrownTridents}). Config: {@code trident}. */
@AutoService(RuneModule.class)
public final class TridentModule implements RuneModule {

    private ThrownTridents tridents;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, HeartbeatModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FileConfiguration config = ctx.plugin().getConfig();
        ThrownTridents.Settings settings = new ThrownTridents.Settings(
                config.getInt("trident.loyalty-level"),
                (int) Math.round(config.getDouble("trident.max-flight-seconds") * 20),
                config.getDouble("trident.max-distance"),
                ctx.config().tools().tridentThrowDamage());
        ToolMastery mastery = ctx.get(ToolMastery.class);
        tridents = ctx.provide(
                ThrownTridents.class,
                new ThrownTridents(
                        settings,
                        ctx.get(ItemRegistry.class),
                        ctx.get(ToolLoadout.class),
                        ctx.get(ShotWeapon.class),
                        mastery));
        mastery.addAwayWeapons(tridents);
        ctx.listen(tridents);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> tridents.tick(player));
    }

    @Override
    public void disable() {
        if (tridents != null) {
            org.bukkit.Bukkit.getOnlinePlayers().forEach(tridents::recallAll);
        }
    }
}

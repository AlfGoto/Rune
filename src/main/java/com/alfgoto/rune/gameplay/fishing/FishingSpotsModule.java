package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import com.alfgoto.rune.gameplay.places.PlacesModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Random;
import java.util.Set;
import org.bukkit.Server;

/** The {@link FishingSpots} service: its beat, and no bite outside a spot. */
@AutoService(RuneModule.class)
public final class FishingSpotsModule implements RuneModule {

    private static final int BEAT_TICKS = 10;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(PlacesModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Server server = ctx.plugin().getServer();
        FishingSpots spots = ctx.provide(
                FishingSpots.class,
                new FishingSpots(
                        ctx.get(PlaceRegistry.class),
                        SpotSettings.load(ctx.plugin().getConfig()),
                        BukkitSpotWorld::new,
                        server::getOnlinePlayers,
                        server::getCurrentTick,
                        new Random()));
        ctx.get(Heartbeat.class).every(BEAT_TICKS, (player, effects) -> spots.beat(player));
        ctx.listen(new FishingBiteListener(spots));
    }
}

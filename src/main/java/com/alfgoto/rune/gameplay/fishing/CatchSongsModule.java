package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The bite song and the loot songs: when they play ({@link CatchSongs}). */
@AutoService(RuneModule.class)
public final class CatchSongsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        CatchSongs songs = new CatchSongs(ctx.plugin().getConfig().getInt("fishing.song.bite-interval-ticks"));
        ctx.listen(songs);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> songs.beat(player));
    }
}

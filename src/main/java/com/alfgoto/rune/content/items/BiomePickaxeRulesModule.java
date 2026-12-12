package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.places.PlaceDetector;
import com.alfgoto.rune.gameplay.places.PlacesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Says where the Affinity Traits of kept items apply (Ocean, and everywhere). No Rune is created: these
 * effects only exist as Trait bindings.
 */
@AutoService(RuneModule.class)
public final class BiomePickaxeRulesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(SpeedModule.class, PlacesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        SpeedBonuses speed = ctx.get(SpeedBonuses.class);
        PlaceDetector detector = ctx.get(PlaceDetector.class);

        speed.registerAffinity(BiomePickaxeTraits.AFFINITY_OCEAN, (player, block) -> detector.isIn(player, "ocean"));
        speed.registerAffinity(BiomePickaxeTraits.AFFINITY_EVERYWHERE, (player, block) -> true);
    }
}

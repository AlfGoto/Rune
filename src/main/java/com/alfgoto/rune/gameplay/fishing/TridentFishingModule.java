package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.weapons.ThrownTridents;
import com.alfgoto.rune.gameplay.weapons.TridentModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Fishing with the Trident: spots appear while it is held, and a throw into one catches ({@link TridentFishing}). */
@AutoService(RuneModule.class)
public final class TridentFishingModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                TridentModule.class,
                FishingSpotsModule.class,
                FishingLootModule.class,
                CatchXpModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FishingSpots spots = ctx.get(FishingSpots.class);
        spots.addSpotItem(runeTrident(ctx.get(ItemRegistry.class)));
        ctx.get(ThrownTridents.class)
                .addFlightWatcher(new TridentFishing(
                        spots,
                        ctx.get(FishingLoot.class),
                        ctx.get(CatchXpListener.class),
                        RandomGenerator.getDefault()));
    }

    /** The plugin's Trident. A vanilla one never fishes. */
    static Predicate<ItemStack> runeTrident(ItemRegistry items) {
        return stack -> stack.getType() == Material.TRIDENT
                && items.of(stack)
                        .flatMap(items::toolStats)
                        .filter(stats -> stats.kind() == ToolKind.TRIDENT)
                        .isPresent();
    }
}

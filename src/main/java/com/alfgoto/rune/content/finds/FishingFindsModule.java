package com.alfgoto.rune.content.finds;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.finds.FindDef;
import com.alfgoto.rune.gameplay.finds.FindDroppedEvent;
import com.alfgoto.rune.gameplay.finds.FindRegistry;
import com.alfgoto.rune.gameplay.finds.FindsModule;
import com.alfgoto.rune.gameplay.fishing.FishingCatchEvent;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.FishingLootModule;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemReward;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * The Fishing Finds (docs/jobs/fishing.md, "Finds"): Black Pearl (oceans), Glowing Scale (caves), Ember Scale (Nether)
 * and Golden Hook (everywhere). Each is an entry of the fishing loot, in the Finds share, for its spot families only.
 * A caught one fires {@link FindDroppedEvent}, like every Find. The weights come from {@code finds.<id>} in the config.
 */
@AutoService(RuneModule.class)
public final class FishingFindsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, FindsModule.class, FishingLootModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Map<String, FindDef> caught = new HashMap<>();
        find(ctx, caught, "black_pearl", Rarity.RARE, Set.of(SpotFamily.OCEAN));
        find(ctx, caught, "glowing_scale", Rarity.RARE, Set.of(SpotFamily.CAVE));
        find(ctx, caught, "ember_scale", Rarity.RARE, Set.of(SpotFamily.NETHER));
        find(ctx, caught, "golden_hook", Rarity.LEGENDARY, EnumSet.allOf(SpotFamily.class));
        ctx.listen(new CatchListener(ctx.get(ItemRegistry.class), caught));
    }

    private static void find(
            RuneContext ctx, Map<String, FindDef> caught, String id, Rarity rarity, Set<SpotFamily> families) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ConfigFinds.register(
                        ctx,
                        items,
                        ctx.get(FindRegistry.class),
                        ctx.plugin().getConfig().getConfigurationSection("finds"),
                        id,
                        rarity,
                        FishingJobModule.FISHING)
                .filter(def -> def.chance() > 0)
                .ifPresent(def -> {
                    caught.put(id, def);
                    ctx.get(FishingLoot.class)
                            .add(
                                    FishingLoot.Kind.FINDS,
                                    new ItemReward(items, id, 1, 1),
                                    def.chance(),
                                    rarity,
                                    families);
                });
    }

    /** Announces a caught Find, so it gets the Find sound and particle. */
    private static final class CatchListener implements Listener {
        private final ItemRegistry items;
        private final Map<String, FindDef> caught;

        private CatchListener(ItemRegistry items, Map<String, FindDef> caught) {
            this.items = items;
            this.caught = caught;
        }

        @EventHandler
        public void onCatch(FishingCatchEvent event) {
            items.of(event.drop().icon())
                    .map(RuneItem::id)
                    .map(caught::get)
                    .ifPresent(def -> event.getPlayer()
                            .getServer()
                            .getPluginManager()
                            .callEvent(new FindDroppedEvent(def, event.bobber(), 1, event.getPlayer())));
        }
    }
}

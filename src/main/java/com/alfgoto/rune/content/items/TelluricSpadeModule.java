package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.excavation.SkyRepair;
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Telluric Spade (docs/jobs/excavation.md): the Legendary of the Sturdy shovel line (mirrors Briseroc and the
 * Elder Axe). Legendary, diamond tier, Capacity 18. It keeps the Sapper's Sturdy without its slowness, has a chance to
 * triple a Find, digs faster (always on) and repairs itself under open sky in daylight. Numbers: config
 * {@code traits.telluric_spade}. Needs a Blueprint, given at Excavation Level 22 (config {@code blueprints.milestones}).
 * Recipe: Sapper's Shovel + Legendary Core + 2 beacons + 2 netherite blocks + 1 heart of the sea (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class TelluricSpadeModule implements RuneModule {

    static final String ID = "telluric_spade";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                BlueprintsModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ExcavationFindsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double sturdy = ctx.config().traitNumber("sappers_shovel", "sturdy_percent", 95);
        double triple = ctx.config().traitNumber(ID, "triple_find_percent", 40);
        double speed = ctx.config().traitNumber(ID, "speed", 20);
        double repair = ctx.config().traitNumber(ID, "repair_per_second", 2);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.SHOVEL, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always("sturdy", sturdy),
                                TraitBinding.always(FindChance.TRIPLE_ID, triple),
                                TraitBinding.always("haste", speed),
                                TraitBinding.always(SkyRepair.ID, repair))
                        .described("sturdy", sturdy)
                        .described("triple", triple)
                        .described("speed", speed)));

        ctx.get(RecipeBook.class).register(CraftingRecipe.blueprint(ID,
                ctx.get(JobRegistry.class).registry().get("excavation"), ID, 1,
                List.of("NBN", "CSB", " H "), Map.of(
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'B', Ingredient.vanilla(Material.BEACON),
                        'C', Ingredient.rune("legendary_core"),
                        'S', Ingredient.rune("sappers_shovel"),
                        'H', Ingredient.vanilla(Material.HEART_OF_THE_SEA))));
        ctx.get(Blueprints.class).register(new Blueprint(ID));

        SkyRepair skyRepair = new SkyRepair(ctx.plugin(), items, ctx.get(ToolLoadout.class),
                ctx.get(BrokenToolListener.class)::isBroken);
        ctx.plugin().getServer().getScheduler()
                .runTaskTimer(ctx.plugin(), skyRepair, SkyRepair.PERIOD_TICKS, SkyRepair.PERIOD_TICKS);
    }
}

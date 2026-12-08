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
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Eldorado Shovel (docs/jobs/excavation.md): the Legendary of the Prospecting shovel line. Legendary, diamond
 * tier, Capacity 18. It keeps the Dowser's glow, stronger ({@code traits.eldorado_shovel.radius} and
 * {@code interval_seconds}), the Panner's nuggets and adds {@code find_chance_percent} Find chance. Needs a
 * Blueprint (desert pyramid chests, Excavation 20+, config {@code structure-loot}). Recipe: Dowser's Shovel +
 * Legendary Core + 2 beacons + 2 netherite blocks + 3 Raw Nuggets (the 4th does not fit a 3x3 grid, same trim as the Soul Shovel).
 */
@AutoService(RuneModule.class)
public final class EldoradoShovelModule implements RuneModule {

    static final String ID = "eldorado_shovel";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                BlueprintsModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ExcavationFindsModule.class,
                PannersShovelModule.class,
                DowsersShovelModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        int radius = (int) ctx.config().traitNumber(ID, "radius", 12);
        int interval = (int) ctx.config().traitNumber(ID, "interval_seconds", 5);
        double find = ctx.config().traitNumber(ID, "find_chance_percent", 100);
        double nugget = ctx.config().traitNumber("panners_shovel", "nugget_chance_percent", 3);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.SHOVEL, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always(DowserShovelListener.ID, radius),
                                TraitBinding.always(DowserShovelListener.INTERVAL_ID, interval),
                                TraitBinding.always(FindChance.ID, find),
                                TraitBinding.always(NuggetDropListener.ID, nugget))
                        .described("radius", radius)
                        .described("interval", interval)
                        .described("find", find)));

        ctx.get(RecipeBook.class).register(CraftingRecipe.blueprint(ID,
                ctx.get(JobRegistry.class).registry().get("excavation"), ID, 1,
                List.of("NBN", "CDB", "RRR"), Map.of(
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'B', Ingredient.vanilla(Material.BEACON),
                        'C', Ingredient.rune("legendary_core"),
                        'D', Ingredient.rune("dowsers_shovel"),
                        'R', Ingredient.rune("raw_nugget"))));
        ctx.get(Blueprints.class).register(new Blueprint(ID));
    }
}

package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.farming.UndergroundNightVisionListener;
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
 * The Mushroom Hoe (docs/jobs/farming.md): Epic, diamond tier, Capacity 14. Trait: Affinity Mushroom Fields (the
 * value of an Affinity Rune at Rank 1) and Night Vision while held underground. Recipe (Farming 18): 3 red mushroom
 * blocks + 2 Abyssal Plates + 2 diamond blocks + Reinforced Handle (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class MushroomHoeModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double affinity = ctx.config().speedRunes().affinityPerRank();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool("mushroom_hoe", Rarity.EPIC, ToolKind.HOE, "mushroom_hoe",
                ToolSpec.DEFAULT.withTrait("mushroom_hoe", 0,
                                TraitBinding.always("affinity_mushroom_fields", affinity),
                                TraitBinding.always(UndergroundNightVisionListener.TRAIT, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("mushroom_hoe",
                ctx.get(JobRegistry.class).registry().get("farming"), 18, "mushroom_hoe", 1,
                List.of("MMM", "PDP", "DH "), Map.of(
                        'M', Ingredient.vanilla(Material.RED_MUSHROOM_BLOCK),
                        'P', Ingredient.rune("abyssal_plate"),
                        'D', Ingredient.vanilla(Material.DIAMOND_BLOCK),
                        'H', Ingredient.rune("reinforced_handle"))));

        int nightVisionTicks =
                (int) Math.round(ctx.config().traitNumber("mushroom_hoe", "night_vision_seconds", 13) * 20);
        UndergroundNightVisionListener listener = new UndergroundNightVisionListener(
                ctx.plugin(), items, ctx.get(ToolLoadout.class), ctx.get(BrokenToolListener.class)::isBroken,
                nightVisionTicks);
        ctx.listen(listener);
        listener.start();
    }
}

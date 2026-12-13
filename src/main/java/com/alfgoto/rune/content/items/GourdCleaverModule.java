package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Gourd Cleaver (docs/jobs/farming.md): a Rare axe of the Farming Job, diamond tier, Capacity 10. Trait: Gourd
 * Vein (a vein of grown pumpkins and melons, 16 blocks). Its Mastery counts pumpkins and melons, +1 Capacity every
 * 500. Recipe (Farming 15): 2 pumpkins + 2 melon blocks + 1 diamond + Gem Setting + Reinforced Handle (the grid is
 * proposed).
 */
@AutoService(RuneModule.class)
public final class GourdCleaverModule implements RuneModule {

    static final String ID = "gourd_cleaver";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                ActiveEffectsModule.class,
                CraftingModule.class,
                TriggersModule.class,
                BlockBreakerModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double maxBlocks = ctx.config().traitNumber(ID, "max_blocks");
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(ID, Rarity.RARE, ToolKind.AXE, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0, TraitBinding.always(GourdVeinListener.EFFECT_ID, maxBlocks))
                        .described("blocks", maxBlocks)));

        ctx.get(ToolMastery.class).registerOwn(
                ID,
                (int) ctx.config().traitNumber(ID, "mastery_actions"),
                FarmingCrops.STEM_FRUITS::contains);

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("farming"), 15, ID, 1,
                List.of("PMP", "DM ", " GH"), Map.of(
                        'P', Ingredient.vanilla(Material.PUMPKIN),
                        'M', Ingredient.vanilla(Material.MELON),
                        'D', Ingredient.vanilla(Material.DIAMOND),
                        'G', Ingredient.rune("gem_setting"),
                        'H', Ingredient.rune("reinforced_handle"))));

        ctx.listen(new GourdVeinListener(
                items,
                ctx.get(ActiveEffects.class),
                ctx.get(BlockTracker.class),
                ctx.get(BlockBreaker.class),
                ctx.get(BrokenToolListener.class)::isBroken));
    }
}

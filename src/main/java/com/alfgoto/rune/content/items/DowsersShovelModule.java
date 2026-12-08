package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.finds.FindRegistry;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.playerrunes.PlayerEffects;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Dowser's Shovel (docs/jobs/excavation.md): Epic, diamond tier, Capacity 14. Trait: every
 * {@code traits.dowsers_shovel.interval_seconds}, natural blocks within {@code radius} that will drop a Find glow
 * ({@link DowserShovelListener}). An Upgrade of the Panner's Shovel (Excavation 22): the Panner's Shovel + 3 Fossils
 * + Echo Lens + 2 diamond blocks (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class DowsersShovelModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                RunesModule.class,
                PlayerRunesModule.class,
                BlockTrackingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ExcavationFindsModule.class,
                PannersShovelModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        int radius = (int) ctx.config().traitNumber("dowsers_shovel", "radius", 8);
        int interval = (int) ctx.config().traitNumber("dowsers_shovel", "interval_seconds", 10);
        int glow = (int) ctx.config().traitNumber("dowsers_shovel", "glow_seconds", 10);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(
                "dowsers_shovel", Rarity.EPIC, ToolKind.SHOVEL, "dowsers_shovel",
                ToolSpec.DEFAULT.withTrait("dowsers_shovel", 0, TraitBinding.always(DowserShovelListener.ID, radius),
                        TraitBinding.always(DowserShovelListener.INTERVAL_ID, interval))
                        .described("radius", radius)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("dowsers_shovel",
                ctx.get(JobRegistry.class).registry().get("excavation"), 22, "dowsers_shovel", 1,
                List.of("FFF", "PLD", " D "), Map.of(
                        'F', Ingredient.rune("fossil"),
                        'P', Ingredient.rune("panners_shovel"),
                        'L', Ingredient.rune("echo_lens"),
                        'D', Ingredient.vanilla(Material.DIAMOND_BLOCK))));

        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        new DowserShovelListener(
                ctx.plugin(),
                items,
                loadout,
                ctx.get(FindRegistry.class),
                new FindChance(loadout, ctx.get(PlayerEffects.class)),
                ctx.get(BlockTracker.class),
                ctx.get(BrokenToolListener.class)::isBroken,
                interval,
                glow).start();
    }
}

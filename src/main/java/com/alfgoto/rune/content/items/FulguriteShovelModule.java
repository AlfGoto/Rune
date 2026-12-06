package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Fulgurite Shovel (docs/jobs/excavation.md): Rare, diamond tier, Capacity 10. Trait: Affinity Desert
 * (the {@code affinity_desert} speed effect, Desert + Badlands Place), lightning immunity while held, and faster
 * digging during a thunderstorm. Numbers: config {@code traits.fulgurite_shovel.thunder_percent}. Recipe
 * (Excavation 13): 3 Fulgurites + 2 lightning rods + 1 diamond + Gem Setting (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class FulguriteShovelModule implements RuneModule {

    static final String ID = "fulgurite_shovel";
    static final String LIGHTNING_IMMUNITY = "lightning_immunity";
    static final String THUNDER_SPEED = "thunderstorm_speed";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ExcavationFindsModule.class,
                RunesModule.class,
                SpeedModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        double affinity = config.speedRunes().affinityPerRank();
        double thunder = config.traitNumber("fulgurite_shovel", "thunder_percent", 30);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(
                ID, Rarity.RARE, ToolKind.SHOVEL, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                        TraitBinding.always("affinity_desert", affinity),
                        TraitBinding.always(LIGHTNING_IMMUNITY, 1),
                        TraitBinding.always(THUNDER_SPEED, thunder))
                        .described("affinity", affinity)
                        .described("thunder", thunder)));

        ctx.get(SpeedBonuses.class).register(THUNDER_SPEED, (player, block) -> player.getWorld().isThundering());
        ctx.listen(new FulguriteShovelListener(
                items, ctx.get(ToolLoadout.class), ctx.get(BrokenToolListener.class)::isBroken));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("excavation"), 13, ID, 1,
                List.of("FFF", "RDR", " G "), Map.of(
                        'F', Ingredient.rune("fulgurite"),
                        'R', Ingredient.vanilla(Material.LIGHTNING_ROD),
                        'D', Ingredient.vanilla(Material.DIAMOND),
                        'G', Ingredient.rune("gem_setting"))));
    }
}

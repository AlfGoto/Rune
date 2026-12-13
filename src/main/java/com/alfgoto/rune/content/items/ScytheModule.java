package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.crafting.CoreCraftingModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.durability.Unbreaking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Scythe / Faux (docs/jobs/farming.md): Epic hoe, diamond tier, Capacity 14 −3. It has a built-in Sweep at
 * Rank 2: the 3×3 harvest, the sneak-for-one-block rule and the mature-only rule all come from the Sweep effect
 * ({@code SweepListener}, through the shared {@code AreaHarvest}). It is slower and uses more durability (a negative
 * Unbreaking). Numbers: config {@code traits.scythe}. Farming 20, an Upgrade of the Reaper's Hoe (its Runes carry over).
 */
@AutoService(RuneModule.class)
public final class ScytheModule implements RuneModule {

    /** The Sweep effect id and its 3×3 Rank (see {@code SweepListener.EFFECT_ID}, {@code SweepListener.size}). */
    private static final String SWEEP = "sweep";

    private static final int FULL_RANK = 2;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CoreCraftingModule.class,
                SpeedToolsModule.class, CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double slower = config.traitNumber("scythe", "slower_percent");
        double extraUse = config.traitNumber("scythe", "extra_durability_percent");
        int capacity = (int) -config.traitNumber("scythe", "capacity_penalty");
        ctx.get(ItemRegistry.class).register(RuneItem.tool("scythe", Rarity.EPIC, ToolKind.HOE, "scythe",
                ToolSpec.DEFAULT.withTrait("scythe", capacity,
                        TraitBinding.always(SWEEP, FULL_RANK),
                        TraitBinding.always("efficiency", -slower),
                        TraitBinding.always(Unbreaking.ID, -extraUse))
                        .described("slower", slower)
                        .described("extra", extraUse)));

        // Farming 20. One diamond block is replaced by Golden Wheat Seeds (D15). Layout in docs/jobs/farming.md.
        ctx.get(RecipeBook.class).register(new CraftingRecipe("scythe",
                ctx.get(JobRegistry.class).registry().get("farming"), 20, "scythe", 1,
                List.of("DPW", "GHP"), Map.of(
                        'D', Ingredient.vanilla(Material.DIAMOND_BLOCK),
                        'W', Ingredient.rune("golden_wheat_seeds"),
                        'P', Ingredient.rune("abyssal_plate"),
                        'G', Ingredient.vanilla(Material.GRINDSTONE),
                        'H', Ingredient.rune("reapers_hoe"))));
    }
}

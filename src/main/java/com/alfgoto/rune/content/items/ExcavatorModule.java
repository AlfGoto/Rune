package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.crafting.CoreCraftingModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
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
 * The Excavator / Excavatrice (docs/jobs/excavation.md): Epic shovel, diamond tier, Capacity 14 −3. It has a
 * built-in Tunnel at Rank 3: the 3×3 digging, the sneak-for-one-block rule and the ×0.25 Find roll on the extra
 * blocks all come from the Tunnel effect ({@code TunnelListener}). It is slower; every block of the 3×3 wears the
 * tool (the extra durability use). Numbers: config {@code traits.excavator}. Excavation 20, an Upgrade of the
 * Sirocco Shovel (its Runes carry over).
 */
@AutoService(RuneModule.class)
public final class ExcavatorModule implements RuneModule {

    /** The Tunnel effect id and its 3×3 Rank (see {@code TunnelListener.EFFECT_ID}, {@code TunnelShape}). */
    private static final String TUNNEL = "tunnel";

    private static final int FULL_RANK = 3;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CoreCraftingModule.class,
                SpeedToolsModule.class, CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double slower = config.traitNumber("excavator", "slower_percent", 20);
        int capacity = (int) -config.traitNumber("excavator", "capacity_penalty", 3);
        ctx.get(ItemRegistry.class).register(RuneItem.tool("excavator", Rarity.EPIC, ToolKind.SHOVEL, "excavator",
                ToolSpec.DEFAULT.withTrait("excavator", capacity,
                        TraitBinding.always(TUNNEL, FULL_RANK),
                        TraitBinding.always("efficiency", -slower))
                        .described("slower", slower)));

        // Excavation 20. Layout in docs/jobs/excavation.md.
        ctx.get(RecipeBook.class).register(new CraftingRecipe("excavator",
                ctx.get(JobRegistry.class).registry().get("excavation"), 20, "excavator", 1,
                List.of("DPD", "SKP"), Map.of(
                        'D', Ingredient.vanilla(Material.DIAMOND_BLOCK),
                        'P', Ingredient.rune("abyssal_plate"),
                        'S', Ingredient.vanilla(Material.STICKY_PISTON),
                        'K', Ingredient.rune("sirocco_shovel"))));
    }
}

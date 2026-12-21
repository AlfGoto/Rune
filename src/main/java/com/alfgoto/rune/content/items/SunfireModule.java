package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Sunfire, the Fused Archery Relic (docs/jobs/combat-archery.md): a Legendary bow with both Traits, the Phoenix Bow's
 * fire burst where an arrow lands and the Ghast Wand's fireball every 3rd shot. The listeners of
 * {@link ArcheryRelicsModule} do the work. Numbers: config {@code traits.sunfire}, plus the burst and fireball numbers
 * of {@code traits.phoenix_bow} and {@code traits.ghast_wand}.
 */
@AutoService(RuneModule.class)
public final class SunfireModule implements RuneModule {

    private static final String ID = "sunfire";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ArcheryRelicsModule.class, CraftingModule.class, CombatJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        double radius = config.traitNumber("phoenix_bow", "radius");
        double seconds = config.traitNumber("phoenix_bow", "burn_seconds");
        int every = (int) config.traitNumber(ID, "shots_per_fireball");
        ctx.get(ItemRegistry.class).register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.BOW, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always(PhoenixBurstListener.EFFECT_ID, 1),
                                TraitBinding.always(GhastFireballListener.BOW_EFFECT_ID, every))
                        .described("radius", radius)
                        .described("seconds", seconds)
                        .described("shots", every)
                        .withParticles(RelicLooks.SUNFIRE)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("archery"), 25, ID, 1,
                List.of("NBN", "PCG", "BC "), Map.of(
                        'P', Ingredient.rune("phoenix_bow"),
                        'G', Ingredient.rune("ghast_wand"),
                        'C', Ingredient.rune("legendary_core"),
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'B', Ingredient.vanilla(Material.BEACON))));
    }
}

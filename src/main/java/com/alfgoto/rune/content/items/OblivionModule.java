package com.alfgoto.rune.content.items;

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
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.Withering;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Oblivion / Oubli (docs/jobs/combat-archery.md): the Fused Relic of the Wither Blade and Warden's Fang. Legendary
 * sword (8 · 1.6). It keeps both Traits: the Wither Rune's wither (done by {@code WitherListener}) and the max-health
 * hit (done by {@link CombatRelicsListener}). It has no numbers of its own: it reads
 * {@code traits.wither_blade.percent}, {@code runes.wither.seconds} and {@code traits.wardens_fang.max_health_percent}.
 * Recipe (Combat 25, the Relic level; no Blueprint): both Relics are consumed, with 2 Legendary Cores, 3 netherite
 * blocks and 2 beacons (small decision: the grid has 9 cells).
 */
@AutoService(RuneModule.class)
public final class OblivionModule implements RuneModule {

    static final String ID = "oblivion";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CombatRelicsModule.class,
                CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double witherPercent = config.traitNumber("wither_blade", "percent");
        double witherSeconds = config.runeNumber(Withering.WITHER, "seconds").orElseThrow();
        double health = config.traitNumber("wardens_fang", "max_health_percent");
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.SWORD, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always(Withering.WITHER, witherPercent),
                                TraitBinding.always(CombatRelicsListener.MAX_HEALTH_PERCENT, health))
                        .described("percent", witherPercent)
                        .described("seconds", witherSeconds)
                        .described("health", health)
                        .withParticles(RelicLooks.OBLIVION)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("combat"), 25, ID, 1,
                List.of("BCB", "WNF", "NCN"), Map.of(
                        'W', Ingredient.rune("wither_blade"),
                        'F', Ingredient.rune("wardens_fang"),
                        'C', Ingredient.rune("legendary_core"),
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'B', Ingredient.vanilla(Material.BEACON))));
    }
}

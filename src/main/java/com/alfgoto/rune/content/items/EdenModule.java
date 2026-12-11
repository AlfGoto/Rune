package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.woodcutting.ReplantRules;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Eden / Éden (docs/jobs/farming.md): the Fused Relic of the Harvest Moon and the Verdant Heart. Legendary hoe. It
 * declares the Harvest Moon bindings at {@code traits.eden.radius} / {@code cooldown_seconds} and the Verdant Heart
 * aura at {@code traits.eden.aura_radius}; the listeners of both Relics read the bindings, so Eden has no code of
 * its own. Recipe (Farming 25, the Relic level; no Blueprint): both Relics are consumed (an Upgrade). The 3x3 grid
 * has 9 cells, so 2 of the 4 netherite blocks, the enchanted golden apple (and nothing else) are left out, the same
 * trim as the Worldheart.
 */
@AutoService(RuneModule.class)
public final class EdenModule implements RuneModule {

    static final String ID = "eden";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                HarvestMoonModule.class,
                VerdantHeartModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double radius = config.traitNumber(ID, "radius", 16);
        double cooldown = config.traitNumber(ID, "cooldown_seconds", 15);
        double aura = config.traitNumber(ID, "aura_radius", 8);
        double magnet = config.traitNumber("harvest_moon", "magnet_radius", 4);
        int interval = (int) Math.max(1, config.traitNumber("verdant_heart", "interval_seconds", 10));
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.HOE, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always(HarvestMoonModule.EFFECT_ID, radius),
                                TraitBinding.always(HarvestMoonModule.COOLDOWN_ID, cooldown),
                                TraitBinding.always(ReplantRules.REPLANT, 1),
                                TraitBinding.always(MagnetListener.ID, magnet),
                                TraitBinding.always(VerdantHeartModule.EFFECT_ID, aura))
                        .described("radius", radius)
                        .described("cooldown", cooldown)
                        .described("aura", aura)
                        .described("seconds", interval)
                        .withParticles(RelicLooks.EDEN)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("farming"), 25, ID, 1,
                List.of("NMN", "CHC", "BVB"), Map.of(
                        'M', Ingredient.rune("harvest_moon"),
                        'V', Ingredient.rune("verdant_heart"),
                        'C', Ingredient.rune("legendary_core"),
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'B', Ingredient.vanilla(Material.BEACON),
                        'H', Ingredient.vanilla(Material.HEAVY_CORE))));
    }
}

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
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Sunfire, the Fused Archery Relic (docs/jobs/combat-archery.md): a Legendary wand with both Traits, the Phoenix Bow's
 * fire burst where the laser lands and the Ghast Wand's fireball every 3rd shot. The listeners of
 * {@link ArcheryRelicsModule} do the work. Damage and Attack Speed differ from a plain Legendary wand through two
 * percent effects. Numbers: config {@code traits.sunfire}, plus the burst numbers of {@code traits.phoenix_bow} and the
 * fireball power of {@code traits.ghast_wand}.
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
        double range = config.traitNumber(ID, "range");
        double damage = config.traitNumber(ID, "damage_percent");
        double slower = config.traitNumber(ID, "attack_speed_penalty");
        int every = (int) config.traitNumber(ID, "shots_per_fireball");
        ctx.get(ItemRegistry.class).register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.WAND, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always(WandsModule.RANGE_EFFECT, range),
                                TraitBinding.always(PhoenixBurstListener.EFFECT_ID, 1),
                                TraitBinding.always(GhastFireballListener.EFFECT_ID, every),
                                TraitBinding.always(WeaponDamage.DAMAGE, damage),
                                TraitBinding.always(AttackSpeed.EFFECT, -slower))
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

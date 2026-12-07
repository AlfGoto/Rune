package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.farming.NetherFireResistanceListener;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.places.PlaceDetector;
import com.alfgoto.rune.gameplay.places.PlacesModule;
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
 * The Nether Hoe (docs/jobs/farming.md): Rare, diamond tier, Capacity 10. Trait: Affinity Nether (on a hoe: +1
 * drop chance in the Nether Place, same value as an Affinity Rune at Rank 1) and Fire Resistance while it is in
 * the main hand in the Nether. Recipe (Farming 14): 3 nether wart blocks + 2 blaze rods + 1 diamond + Gem Setting
 * (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class NetherHoeModule implements RuneModule {

    /** The Affinity effect of this hoe. It exists only as a Trait binding (no Rune). */
    static final String AFFINITY_NETHER_HOE = "trait_affinity_nether_hoe";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                SpeedModule.class,
                PlacesModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double affinity = ctx.config().speedRunes().affinityPerRank();
        PlaceDetector detector = ctx.get(PlaceDetector.class);
        ctx.get(SpeedBonuses.class)
                .registerAffinity(AFFINITY_NETHER_HOE, (player, block) -> detector.isIn(player, "nether"));

        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool("nether_hoe", Rarity.RARE, ToolKind.HOE, "nether_hoe",
                ToolSpec.DEFAULT.withTrait("nether_hoe", 0,
                                TraitBinding.always(AFFINITY_NETHER_HOE, affinity),
                                TraitBinding.always(NetherFireResistanceListener.NETHER_FIRE_RESISTANCE, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("nether_hoe",
                ctx.get(JobRegistry.class).registry().get("farming"), 14, "nether_hoe", 1,
                List.of("WWW", "BGB", " D "), Map.of(
                        'W', Ingredient.vanilla(Material.NETHER_WART_BLOCK),
                        'B', Ingredient.vanilla(Material.BLAZE_ROD),
                        'G', Ingredient.rune("gem_setting"),
                        'D', Ingredient.vanilla(Material.DIAMOND))));

        NetherFireResistanceListener fire = new NetherFireResistanceListener(
                ctx.plugin(), items, ctx.get(ToolLoadout.class), ctx.get(BrokenToolListener.class)::isBroken,
                (int) ctx.config().traitNumber(NetherFireResistanceListener.NETHER_FIRE_RESISTANCE, "ticks", 30));
        fire.start();
    }
}

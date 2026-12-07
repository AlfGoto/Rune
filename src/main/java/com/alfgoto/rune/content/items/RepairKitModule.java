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
import com.alfgoto.rune.gameplay.items.RepairKitListener;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * The Repair Kit (CONTEXT.md): Rare, Paper base like the Components. Known from the start (Mining 1, like the
 * Components, since Smithing is not playable yet): diamond + Amber + golden carrot + 2 pale oak logs → 2 kits.
 * The anvil rules are in {@link RepairKitListener}; numbers in {@code repair-kit.*} of the config.
 */
@AutoService(RuneModule.class)
public final class RepairKitModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, CraftingModule.class, CoreItemsModule.class, CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        // No texture yet: the generic test model (rune:test_rune) until repair_kit.png is made.
        items.register(new RuneItem(RepairKitListener.KIT_ID, Rarity.RARE, Material.PAPER, "test_rune"));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(RepairKitListener.KIT_ID,
                ctx.get(JobRegistry.class).registry().get("mining"), 1, RepairKitListener.KIT_ID, 2,
                List.of(" A ", "LDL", " G "), Map.of(
                        'A', Ingredient.rune("amber"),
                        'D', Ingredient.vanilla(Material.DIAMOND),
                        'G', Ingredient.vanilla(Material.GOLDEN_CARROT),
                        'L', Ingredient.vanilla(Material.PALE_OAK_LOG))));

        FileConfiguration config = ctx.plugin().getConfig();
        ctx.listen(new RepairKitListener(items,
                config.getDouble("repair-kit.restore-fraction", 0.25),
                config.getInt("repair-kit.levels-per-kit", 1)));
    }
}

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
 * The Repair Kit (CONTEXT.md): Rare, Paper base like the Components. Unlocked at Mining Level 2
 * (repair-kit.unlock-level), so it shows as a level-up unlock: diamond + Amber + golden carrot + 2 pale oak logs → 2 kits.
 * The anvil rules are in {@link RepairKitListener}; numbers in {@code repair-kit.*} of the config.
 */
@AutoService(RuneModule.class)
public final class RepairKitModule implements RuneModule {

    /** Mining Level of the recipe when the config has no repair-kit.unlock-level. */
    static final int DEFAULT_UNLOCK_LEVEL = 2;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, CraftingModule.class, CoreItemsModule.class, CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(new RuneItem(RepairKitListener.KIT_ID, Rarity.RARE, Material.PAPER, RepairKitListener.KIT_ID));

        FileConfiguration config = ctx.plugin().getConfig();
        ctx.get(RecipeBook.class).register(new CraftingRecipe(RepairKitListener.KIT_ID,
                ctx.get(JobRegistry.class).registry().get("mining"),
                config.getInt("repair-kit.unlock-level", DEFAULT_UNLOCK_LEVEL), RepairKitListener.KIT_ID, 2,
                List.of(" A ", "LDL", " G "), Map.of(
                        'A', Ingredient.rune("amber"),
                        'D', Ingredient.vanilla(Material.DIAMOND),
                        'G', Ingredient.vanilla(Material.GOLDEN_CARROT),
                        'L', Ingredient.vanilla(Material.PALE_OAK_LOG))));

        ctx.listen(new RepairKitListener(items,
                config.getDouble("repair-kit.restore-fraction", 0.25),
                config.getInt("repair-kit.levels-per-kit", 1)));
    }
}

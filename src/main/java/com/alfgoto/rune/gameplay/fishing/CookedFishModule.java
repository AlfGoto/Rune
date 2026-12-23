package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.CampfireRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.SmokingRecipe;

/**
 * Cooked fish (docs/jobs/fishing/cooked-fish.md): the furnace, smoker and campfire recipe of every sized fish, and
 * what eating a cooked one gives. Config: {@code fishing.cooked-fish.cooking}.
 *
 * <p>The recipes are added one tick later, once content has added its fish and every item redrawer exists. They take
 * the exact fish, so each kind and size cooks into its own item.
 */
@AutoService(RuneModule.class)
public final class CookedFishModule implements RuneModule {

    private static final String COOKING = "fishing.cooked-fish.cooking.";

    private final List<NamespacedKey> recipes = new ArrayList<>();

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(SizedFishModule.class, ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        SizedFish fish = ctx.get(SizedFish.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ctx.listen(new CookedFishListener(fish, items));
        ctx.plugin().getServer().getScheduler().runTask(ctx.plugin(), () -> addRecipes(ctx, fish, items));
    }

    private void addRecipes(RuneContext ctx, SizedFish fish, ItemRegistry items) {
        FileConfiguration config = ctx.plugin().getConfig();
        float xp = (float) config.getDouble(COOKING + "xp");
        int furnace = config.getInt(COOKING + "furnace-seconds") * 20;
        int smoker = config.getInt(COOKING + "smoker-seconds") * 20;
        int campfire = config.getInt(COOKING + "campfire-seconds") * 20;
        for (SizedFish.Fish kind : fish.all()) {
            RecipeChoice input = new RecipeChoice.ExactChoice(items.create(items.get(kind.itemId()), 1));
            ItemStack cooked = items.create(items.get(kind.cookedItemId()), 1);
            NamespacedKey furnaceKey = key(ctx, "furnace_", kind);
            NamespacedKey smokerKey = key(ctx, "smoker_", kind);
            NamespacedKey campfireKey = key(ctx, "campfire_", kind);
            Bukkit.addRecipe(new FurnaceRecipe(furnaceKey, cooked, input, xp, furnace));
            Bukkit.addRecipe(new SmokingRecipe(smokerKey, cooked, input, xp, smoker));
            Bukkit.addRecipe(new CampfireRecipe(campfireKey, cooked, input, xp, campfire));
            recipes.addAll(List.of(furnaceKey, smokerKey, campfireKey));
        }
    }

    @Override
    public void disable() {
        recipes.forEach(Bukkit::removeRecipe);
        recipes.clear();
    }

    private static NamespacedKey key(RuneContext ctx, String block, SizedFish.Fish fish) {
        return new NamespacedKey(ctx.plugin(), block + fish.cookedItemId());
    }
}

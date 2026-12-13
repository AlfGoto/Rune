package com.alfgoto.rune.content.customblocks;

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
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

/**
 * The tungsten chain (docs/jobs/mining.md, "Tungsten ore"): raw tungsten (what the ore drops), tungsten ingot (smelted
 * in a furnace or a blast furnace) and tungsten block (9 ingots, and back). The block is an item only: its base is
 * paper, so it can never be placed. Numbers come from {@code custom-blocks.tungsten_smelting}.
 *
 * <p>No shared helper registers smelting recipes, so the two cooking recipes are added here with Bukkit, one tick
 * later (once every item redrawer exists), like the {@link RecipeBook}. They take an exact stack of raw tungsten, so
 * plain paper never smelts.
 */
@AutoService(RuneModule.class)
public final class TungstenItemsModule implements RuneModule {

    static final String RAW = "raw_tungsten";
    static final String INGOT = "tungsten_ingot";
    static final String BLOCK = "tungsten_block";
    private static final String FURNACE_KEY = "smelt_raw_tungsten";
    private static final String BLAST_KEY = "blast_raw_tungsten";

    private RuneContext context;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, CraftingModule.class, CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        context = ctx;
        ItemRegistry items = ctx.get(ItemRegistry.class);
        // Paper underneath, like the Finds and the tungsten ore: not a block item, so none of them can be placed.
        items.register(new RuneItem(RAW, Rarity.UNCOMMON, Material.PAPER, RAW));
        items.register(new RuneItem(INGOT, Rarity.RARE, Material.PAPER, INGOT));
        items.register(new RuneItem(BLOCK, Rarity.EPIC, Material.PAPER, BLOCK));

        RecipeBook book = ctx.get(RecipeBook.class);
        Job mining = ctx.get(JobRegistry.class).registry().get("mining");
        book.register(new CraftingRecipe(BLOCK, mining, 1, BLOCK, 1,
                List.of("III", "III", "III"), Map.of('I', Ingredient.rune(INGOT))));
        book.register(new CraftingRecipe("tungsten_ingot_from_block", mining, 1, INGOT, 9,
                List.of("B"), Map.of('B', Ingredient.rune(BLOCK))));

        ConfigurationSection smelting =
                ctx.plugin().getConfig().getConfigurationSection("custom-blocks.tungsten_smelting");
        double xp = number(smelting, "xp", 0.7);
        int furnaceTicks = (int) Math.round(number(smelting, "furnace-seconds", 10) * 20);
        int blastTicks = (int) Math.round(number(smelting, "blast-seconds", 5) * 20);
        ctx.plugin().getServer().getScheduler().runTask(ctx.plugin(), () -> {
            ItemStack raw = items.create(items.get(RAW), 1);
            ItemStack ingot = items.create(items.get(INGOT), 1);
            RecipeChoice input = new RecipeChoice.ExactChoice(raw);
            Bukkit.addRecipe(new FurnaceRecipe(key(ctx, FURNACE_KEY), ingot, input, (float) xp, furnaceTicks));
            Bukkit.addRecipe(new BlastingRecipe(key(ctx, BLAST_KEY), ingot.clone(), input, (float) xp, blastTicks));
        });
    }

    @Override
    public void disable() {
        if (context != null) {
            Bukkit.removeRecipe(key(context, FURNACE_KEY));
            Bukkit.removeRecipe(key(context, BLAST_KEY));
        }
    }

    private static NamespacedKey key(RuneContext ctx, String id) {
        return new NamespacedKey(ctx.plugin(), id);
    }

    private double number(ConfigurationSection section, String key, double fallback) {
        if (section != null && section.get(key) instanceof Number value && value.doubleValue() > 0) {
            return value.doubleValue();
        }
        context.logger().severe("Config 'custom-blocks.tungsten_smelting." + key + "' must be a number above 0.");
        return fallback;
    }
}

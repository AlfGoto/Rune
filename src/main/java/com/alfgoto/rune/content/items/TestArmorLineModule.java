package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.ArmorLine;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/**
 * The test armor line: proves {@link ArmorLine} (20 pieces, 20 recipes, Upgrade chain). Every id starts with
 * {@code test_}, so it is hidden from the recipe book and from loot. Not a real line: the real ones
 * (Bulwark, Gale, Storm, Verdant) each get their own ticket.
 */
@AutoService(RuneModule.class)
public final class TestArmorLineModule implements RuneModule {

    /** Id of the line: its pieces are {@code test_<rarity>_<piece>}. */
    public static final String LINE = "test";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, CraftingModule.class, CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ArmorLine.named(LINE, ctx.get(JobRegistry.class).registry().get("mining"))
                .model("test_rune")
                .trait(ArmorKind.HELMET, "test_line_helmet")
                .trait(ArmorKind.CHESTPLATE, "test_line_chestplate")
                .trait(ArmorKind.LEGGINGS, "test_line_leggings")
                .trait(ArmorKind.BOOTS, "test_line_boots")
                .materials(Rarity.COMMON, Ingredient.vanilla(Material.COBBLESTONE))
                .materials(Rarity.UNCOMMON, Ingredient.vanilla(Material.BRICK))
                .materials(Rarity.RARE, Ingredient.vanilla(Material.AMETHYST_SHARD))
                .materials(Rarity.EPIC, Ingredient.vanilla(Material.PRISMARINE_SHARD))
                .materials(Rarity.LEGENDARY, Ingredient.vanilla(Material.NETHER_STAR))
                .level(Rarity.UNCOMMON, 5)
                .level(Rarity.RARE, 10)
                .level(Rarity.EPIC, 15)
                .level(Rarity.LEGENDARY, 20)
                .register(ctx.get(ItemRegistry.class), ctx.get(RecipeBook.class), ctx.config());
    }
}

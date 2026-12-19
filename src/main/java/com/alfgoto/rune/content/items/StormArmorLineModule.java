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
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Storm armor line (D7, D8): the Damage line, unlocked by Woodcutting, all 5 Rarities (20 pieces). The helmet
 * and boots add lightning on hit ({@link #STRIKE}), the chestplate and leggings add harder hits ({@link #MIGHT});
 * {@link StormListener} does both. Materials mix Mining (copper, diamond, tungsten ingot) and Woodcutting (dark oak
 * log, Golden Log). Numbers: config {@code traits.storm_<piece>.<rarity>} and {@code traits.storm}. Table:
 * {@code docs/armor-lines.md}.
 */
@AutoService(RuneModule.class)
public final class StormArmorLineModule implements RuneModule {

    public static final String LINE = "storm";
    /** Effect: percent chance of a lightning strike on the target of each melee hit (per piece). */
    public static final String STRIKE = "storm_strike";
    /** Effect: percent more melee damage. */
    public static final String MIGHT = "storm_might";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, CraftingModule.class, CoreJobsModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ArmorLine.named(LINE, ctx.get(JobRegistry.class).registry().get("woodcutting"))
                .model((kind, rarity) -> ArmorLine.pieceId(LINE, rarity, kind))
                .trait(ArmorKind.HELMET, STRIKE)
                .trait(ArmorKind.CHESTPLATE, MIGHT)
                .trait(ArmorKind.LEGGINGS, MIGHT)
                .trait(ArmorKind.BOOTS, STRIKE)
                .materials(Rarity.COMMON, Ingredient.vanilla(Material.COPPER_INGOT))
                .materials(Rarity.UNCOMMON, Ingredient.vanilla(Material.DARK_OAK_LOG))
                .materials(Rarity.RARE, Ingredient.vanilla(Material.DIAMOND))
                // D9: rare Job materials gate the top tiers (Mining: tungsten ingot; Woodcutting: Golden Log).
                .materials(Rarity.EPIC, Ingredient.rune("tungsten_ingot"))
                .materials(Rarity.LEGENDARY, Ingredient.rune("golden_log"))
                .level(Rarity.UNCOMMON, 4)
                .level(Rarity.RARE, 11)
                .level(Rarity.EPIC, 18)
                .level(Rarity.LEGENDARY, 25)
                .equipment(rarity -> "rune:" + LINE + "_" + rarity.id())
                .register(ctx.get(ItemRegistry.class), ctx.get(RecipeBook.class), ctx.config());
        ctx.listen(new StormListener(ctx.get(ActiveEffects.class), ctx.config().traitNumber(LINE, "lightning_damage")));
    }
}

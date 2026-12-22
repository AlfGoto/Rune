package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.ArmorLine;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * The Verdant armor line (D8, survival): Common to Legendary (20 pieces). Unlocked by Excavation (D7);
 * recipes use Farming and Excavation materials. Each piece has its own Trait, see {@link VerdantListener}; numbers in
 * config {@code config/verdant.yml}.
 */
@AutoService(RuneModule.class)
public final class VerdantArmorModule implements RuneModule {

    /** Id of the line: its pieces are {@code verdant_<rarity>_<piece>}. */
    public static final String LINE = "verdant";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                CoreJobsModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FileConfiguration levels = ctx.plugin().getConfig();
        ArmorLine.named(LINE, CoreJobs.EXCAVATION)
                .model((kind, rarity) -> ArmorLine.pieceId(LINE, rarity, kind))
                .trait(ArmorKind.HELMET, VerdantListener.FOOD_HEAL)
                .trait(ArmorKind.CHESTPLATE, VerdantListener.REGEN)
                .trait(ArmorKind.LEGGINGS, VerdantListener.HUNGER_SAVE)
                .trait(ArmorKind.BOOTS, VerdantListener.FOOD_SATURATION)
                // Farming: wheat, then hay. Excavation: clay.
                .materials(Rarity.COMMON, Ingredient.vanilla(Material.WHEAT))
                .materials(Rarity.UNCOMMON, Ingredient.vanilla(Material.CLAY_BALL))
                .materials(Rarity.RARE, Ingredient.vanilla(Material.HAY_BLOCK))
                // Rare materials (D9): a Farming Find, then an Excavation Find (ids of the Finds modules).
                .materials(Rarity.EPIC, Ingredient.rune("golden_wheat_seeds"))
                .materials(Rarity.LEGENDARY, Ingredient.rune("crystallized_soul"))
                .equipment(rarity -> "rune:" + LINE + "_" + rarity.id())
                .level(Rarity.UNCOMMON, levels.getInt("verdant.unlock-level.uncommon"))
                .level(Rarity.RARE, levels.getInt("verdant.unlock-level.rare"))
                .level(Rarity.EPIC, levels.getInt("verdant.unlock-level.epic"))
                .level(Rarity.LEGENDARY, levels.getInt("verdant.unlock-level.legendary"))
                .register(ctx.get(ItemRegistry.class), ctx.get(RecipeBook.class), ctx.config());
        var listener = new VerdantListener(ctx.plugin(), ctx.get(ActiveEffects.class));
        ctx.listen(listener);
        ctx.get(Heartbeat.class).every(VerdantListener.REGEN_TICKS, listener::regenerate);
    }
}

package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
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
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The Gale armor line (D7, D8): Movement. All 5 Rarities (20 pieces). Unlocked by Farming, recipes use
 * Farming + Woodcutting materials. One Trait per piece
 * (numbers: config {@code traits.gale_<piece>.<rarity>}, docs/armor-lines.md).
 */
@AutoService(RuneModule.class)
public final class GaleLineModule implements RuneModule {

    public static final String LINE = "gale";

    private Plugin plugin;
    private GaleEffects gale;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                CoreJobsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FileConfiguration levels = ctx.plugin().getConfig();
        ArmorLine.named(LINE, ctx.get(JobRegistry.class).registry().get("farming"))
                .model((kind, rarity) -> ArmorLine.pieceId(LINE, rarity, kind))
                .trait(ArmorKind.HELMET, GaleEffects.HELMET_SPEED)
                .trait(ArmorKind.CHESTPLATE, GaleEffects.CHESTPLATE_FALL)
                .trait(ArmorKind.LEGGINGS, GaleEffects.LEGGINGS_SPEED)
                .trait(ArmorKind.BOOTS, GaleEffects.BOOTS_JUMP)
                .materials(Rarity.COMMON, Ingredient.vanilla(Material.WHEAT))
                .materials(Rarity.UNCOMMON, Ingredient.vanilla(Material.BAMBOO_BLOCK))
                .materials(Rarity.RARE, Ingredient.vanilla(Material.CHERRY_LOG))
                .materials(Rarity.EPIC, Ingredient.vanilla(Material.PALE_OAK_LOG))
                .rareMaterials(Rarity.EPIC, Ingredient.rune("golden_sapling"))
                .materials(Rarity.LEGENDARY, Ingredient.vanilla(Material.MELON))
                .rareMaterials(Rarity.LEGENDARY, Ingredient.rune("golden_log"), Ingredient.rune("golden_wheat_seeds"))
                .equipment(rarity -> "rune:" + LINE + "_" + rarity.id())
                .level(Rarity.UNCOMMON, levels.getInt("gale.unlock-level.uncommon"))
                .level(Rarity.RARE, levels.getInt("gale.unlock-level.rare"))
                .level(Rarity.EPIC, levels.getInt("gale.unlock-level.epic"))
                .level(Rarity.LEGENDARY, levels.getInt("gale.unlock-level.legendary"))
                .register(ctx.get(ItemRegistry.class), ctx.get(RecipeBook.class), ctx.config());
        plugin = ctx.plugin();
        gale = new GaleEffects(ctx.get(ActiveEffects.class), new AttributeLayers(plugin));
        ctx.get(Heartbeat.class).every(2, (player, e) -> gale.apply(player));
        plugin.getServer().getPluginManager().registerEvents(gale, plugin);
    }

    @Override
    public void disable() {
        if (gale == null) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            gale.clear(player);
        }
    }
}

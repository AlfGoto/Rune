package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.customblocks.TungstenItemsModule;
import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.content.runes.ThornsModule;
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
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The Bulwark armor line (D7, D8): the Tank line, Common to Legendary (20 pieces). Unlocked by Mining, recipes use
 * Mining + Excavation materials (Epic: tungsten ingot, Legendary: Crystallized Soul).
 *
 * <p>Traits (numbers: config {@code traits.bulwark_<piece>.<rarity>}, docs/armor-lines.md):
 * <ul>
 *   <li>helmet: Projectile Protection (percent, the Rune's effect)
 *   <li>chestplate: Protection (percent, the Rune's effect)
 *   <li>leggings: Thorns (level, the Rune's effect, done by the Thorns listener)
 *   <li>boots: knockback resistance (percent), one {@link AttributeLayers} layer
 * </ul>
 */
@AutoService(RuneModule.class)
public final class BulwarkModule implements RuneModule {

    public static final String LINE = "bulwark";

    /** Effect id of the boots Trait: knockback resistance, in percent (100 = no knockback). */
    public static final String KNOCKBACK = "bulwark_knockback";

    private static final String TUNGSTEN_INGOT = "tungsten_ingot";
    private static final String CRYSTALLIZED_SOUL = "crystallized_soul";

    /** Checks 4 times a second, so a piece put on or taken off is felt at once. */
    private static final int PERIOD_TICKS = 5;

    private Plugin plugin;
    private AttributeLayers layers;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                CoreJobsModule.class,
                ThornsModule.class,
                TungstenItemsModule.class,
                ExcavationFindsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ArmorLine.named(LINE, ctx.get(JobRegistry.class).registry().get("mining"))
                .model((kind, rarity) -> ArmorLine.pieceId(LINE, rarity, kind))
                .equipment(rarity -> "rune:" + LINE + "_" + rarity.id())
                .trait(ArmorKind.HELMET, PlayerRuneIds.PROJECTILE_PROTECTION)
                .trait(ArmorKind.CHESTPLATE, PlayerRuneIds.PROTECTION)
                .trait(ArmorKind.LEGGINGS, ThornsModule.ID)
                .trait(ArmorKind.BOOTS, KNOCKBACK)
                // Mining (cobblestone, iron) + Excavation (clay bricks).
                .materials(Rarity.COMMON, Ingredient.vanilla(Material.COBBLESTONE))
                .materials(Rarity.UNCOMMON, Ingredient.vanilla(Material.BRICK))
                .materials(Rarity.RARE, Ingredient.vanilla(Material.IRON_INGOT))
                // D9: tungsten (Mining) at Epic, a Crystallized Soul (Excavation Find) at Legendary.
                .materials(Rarity.EPIC, Ingredient.rune(TUNGSTEN_INGOT))
                .materials(Rarity.LEGENDARY, Ingredient.rune(CRYSTALLIZED_SOUL))
                .level(Rarity.UNCOMMON, 5)
                .level(Rarity.RARE, 10)
                .level(Rarity.EPIC, 18)
                .level(Rarity.LEGENDARY, 22)
                .register(ctx.get(ItemRegistry.class), ctx.get(RecipeBook.class), ctx.config());

        plugin = ctx.plugin();
        layers = new AttributeLayers(plugin);
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> apply(effects, player));
    }

    private void apply(ActiveEffects effects, Player player) {
        double percent = Math.min(100, Math.max(0, effects.total(player, KNOCKBACK)));
        layers.set(player, Attribute.KNOCKBACK_RESISTANCE, KNOCKBACK, percent / 100, Operation.ADD_NUMBER);
    }

    @Override
    public void disable() {
        if (layers == null) {
            return;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            layers.clear(player, Attribute.KNOCKBACK_RESISTANCE, KNOCKBACK);
        }
    }
}

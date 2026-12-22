package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.crafting.ArmorLine;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.playerrunes.DashRune;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Icarus (docs/jobs/agility.md): the Legendary chestplate that the Legendary Gale Tunic is Upgraded into. Its Trait is
 * three bindings: the wings of the Elytra Rune, a Dash of Rank {@code traits.icarus.dash_rank} and the Gale Tunic's
 * less fall damage. The Elytra and Dash code does the rest: a Dash Rune adds its blocks to the Trait's Dash. Needs
 * a Blueprint (End City chests, Agility 25, config {@code structure-loot}).
 */
@AutoService(RuneModule.class)
public final class IcarusModule implements RuneModule {

    static final String ID = "icarus";
    /** Look preset of the feathers and wax left behind in the air. */
    static final String FLIGHT_LOOK = "icarus_flight";

    /** Ticks between two puffs of the flight look. */
    static final int LOOK_PERIOD_TICKS = 4;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                BlueprintsModule.class,
                CoreItemsModule.class,
                GaleLineModule.class,
                AgilityJobModule.class,
                HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        DashRune.Settings dash = DashRune.Settings.from(ctx.config());
        int rank = (int) ctx.config().traitNumber(ID, "dash_rank");
        double distance = dash.distanceAt(rank);
        // The Gale Tunic's Trait, at the number of the Legendary one.
        double fall = ctx.config().traitNumber("gale_chestplate", Rarity.LEGENDARY.id());
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.armor(ID, Rarity.LEGENDARY, ID,
                ArmorSpec.of(ArmorKind.CHESTPLATE)
                        .withTrait(ID, 0,
                                TraitBinding.always(GaleEffects.CHESTPLATE_FALL, fall),
                                TraitBinding.always(PlayerRuneIds.ELYTRA, 1),
                                TraitBinding.always(PlayerRuneIds.DASH, distance))
                        .described("distance", distance)
                        .described("cooldown", dash.cooldownAt(rank))
                        .withEquipment("rune:" + ID)));

        ctx.get(RecipeBook.class).register(CraftingRecipe.blueprint(ID,
                AgilityJobModule.AGILITY, ID, 1,
                List.of(" E ", "NTN", " C "), Map.of(
                        'E', Ingredient.vanilla(Material.ELYTRA),
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'T', Ingredient.rune(
                                ArmorLine.pieceId(GaleLineModule.LINE, Rarity.LEGENDARY, ArmorKind.CHESTPLATE)),
                        'C', Ingredient.rune("legendary_core"))));
        ctx.get(Blueprints.class).register(new Blueprint(ID));

        ctx.get(Heartbeat.class).every(LOOK_PERIOD_TICKS, (player, effects) -> flightLook(items, player));
    }

    private static void flightLook(ItemRegistry items, Player player) {
        if (!player.isGliding()) {
            return;
        }
        ItemStack chest = player.getInventory().getChestplate();
        if (chest == null || items.of(chest).filter(item -> item.id().equals(ID)).isEmpty()) {
            return;
        }
        EffectUsedEvent.fire(player, FLIGHT_LOOK, player.getLocation(), List.of(), 0);
    }
}

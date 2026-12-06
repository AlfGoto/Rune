package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

/**
 * The Amber Shovel (docs/jobs/excavation.md): Rare, diamond tier, Capacity 10. Trait: Affinity Jungle (the value of
 * an Affinity Rune at Rank 1) and poison immunity while it is in the main hand. Recipe (Excavation 10): 3 Ambers +
 * 2 jungle logs + 1 diamond + Gem Setting (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class AmberShovelModule implements RuneModule {

    /** The effect id of the poison immunity Trait binding. The binding value is 1 (on). */
    public static final String POISON_IMMUNITY = "poison_immunity";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ExcavationFindsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double affinity = ctx.config().speedRunes().affinityPerRank();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool("amber_shovel", Rarity.RARE, ToolKind.SHOVEL, "amber_shovel",
                ToolSpec.DEFAULT.withTrait("amber_shovel", 0,
                                TraitBinding.always("affinity_jungle", affinity),
                                TraitBinding.always(POISON_IMMUNITY, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("amber_shovel",
                ctx.get(JobRegistry.class).registry().get("excavation"), 10, "amber_shovel", 1,
                List.of("AAA", "LGL", " D "), Map.of(
                        'A', Ingredient.rune("amber"),
                        'L', Ingredient.vanilla(Material.JUNGLE_LOG),
                        'G', Ingredient.rune("gem_setting"),
                        'D', Ingredient.vanilla(Material.DIAMOND))));

        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        PoisonImmunity immunity = new PoisonImmunity(items, loadout, ctx.get(BrokenToolListener.class)::isBroken);
        ctx.listen(immunity);
        // Poison already on the player (shovel taken in hand after) is removed too.
        ctx.plugin().getServer().getScheduler().runTaskTimer(ctx.plugin(), () -> {
            for (Player player : ctx.plugin().getServer().getOnlinePlayers()) {
                if (immunity.immune(player)) {
                    player.removePotionEffect(PotionEffectType.POISON);
                }
            }
        }, 10L, 10L);
    }

    /** While an unbroken tool with {@link #POISON_IMMUNITY} is in the main hand, Poison cannot be applied. */
    static final class PoisonImmunity implements Listener {

        private final ItemRegistry items;
        private final ToolLoadout loadout;
        private final Predicate<ItemStack> isBroken;

        PoisonImmunity(ItemRegistry items, ToolLoadout loadout, Predicate<ItemStack> isBroken) {
            this.items = items;
            this.loadout = loadout;
            this.isBroken = isBroken;
        }

        boolean immune(Player player) {
            ItemStack tool = player.getInventory().getItemInMainHand();
            return tool != null
                    && items.of(tool).isPresent()
                    && !isBroken.test(tool)
                    && loadout.total(tool, POISON_IMMUNITY) > 0;
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onPotion(EntityPotionEffectEvent event) {
            if (event.getEntity() instanceof Player player
                    && event.getNewEffect() != null
                    && event.getNewEffect().getType().equals(PotionEffectType.POISON)
                    && immune(player)) {
                event.setCancelled(true);
            }
        }
    }
}

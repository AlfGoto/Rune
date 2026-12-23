package com.alfgoto.rune.content.quests;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.fishing.LavaFishingModule;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.quests.QuestObjective;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.quests.QuestsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The Fishing Place Quest ({@code docs/jobs/fishing/place-quest.md}): catches in one spot family, picked when the Quest
 * is drawn. The Nether is only picked for a player who can already fish in lava.
 */
@AutoService(RuneModule.class)
public final class FishPlaceQuestModule implements RuneModule {

    static final String ID = "fish_place";

    @Override
    public void enable(RuneContext ctx) {
        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        Predicate<ItemStack> broken = ctx.get(BrokenToolListener.class)::isBroken;
        ctx.get(QuestTypeRegistry.class)
                .register(new QuestType(
                                ID,
                                FishingJobModule.FISHING,
                                size(ctx),
                                QuestObjective.byVariant((event, family) ->
                                        event.caught() != null && event.caught().family().equals(family)))
                        .withVariants(
                                Arrays.stream(SpotFamily.values()).map(SpotFamily::id).toList(),
                                (player, family) -> !family.equals(SpotFamily.NETHER.id())
                                        || canFishInLava(player, loadout, broken))
                        .shownAs(Material.FILLED_MAP));
    }

    /** A usable rod with the lava fishing effect anywhere in the inventory. False for an offline (null) player. */
    private static boolean canFishInLava(Player player, ToolLoadout loadout, Predicate<ItemStack> broken) {
        if (player == null) {
            return false;
        }
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null
                    && !item.isEmpty()
                    && !broken.test(item)
                    && Stacking.total(LavaFishingModule.EFFECT, loadout.sources(item, player)) > 0) {
                return true;
            }
        }
        return false;
    }

    /** Base size in catches from {@code quests.fish-place.size} in config.yml. */
    private static int size(RuneContext ctx) {
        String path = "quests.fish-place.size";
        if (!ctx.plugin().getConfig().isInt(path)) {
            throw new IllegalStateException("Missing config.yml key: " + path);
        }
        return ctx.plugin().getConfig().getInt(path);
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(QuestsModule.class, FishingJobModule.class, ItemsModule.class, RunesModule.class);
    }
}

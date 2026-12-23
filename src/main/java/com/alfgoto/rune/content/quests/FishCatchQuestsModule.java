package com.alfgoto.rune.content.quests;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.FishingLootModule;
import com.alfgoto.rune.gameplay.fishing.SizedFish;
import com.alfgoto.rune.gameplay.fishing.SizedFishModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemReward;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Catch;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.quests.QuestObjective;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.quests.QuestsModule;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;

/**
 * The Fishing Quest Types that count what was caught ({@code docs/jobs/fishing.md}, "Quests"): Catch, Size, Variety,
 * Treasure. A fish is any item of the {@link FishingLoot.Kind#FISH} loot, so a new fish counts by itself.
 */
@AutoService(RuneModule.class)
public final class FishCatchQuestsModule implements RuneModule {

    /** Size: the smallest fish that counts (Big). */
    private static final Rarity SIZE_RARITY = Rarity.RARE;

    @Override
    public void enable(RuneContext ctx) {
        QuestTypeRegistry types = ctx.get(QuestTypeRegistry.class);
        RuneRegistry runes = ctx.get(RuneRegistry.class);
        FishKinds fish = new FishKinds(
                ctx.get(FishingLoot.class), ctx.get(SizedFish.class), ctx.get(ItemRegistry.class));
        types.register(quest(ctx, "fish_catch", event -> fish.kindOf(event) != null)
                .shownAs(Material.COD));
        types.register(quest(ctx, "fish_size", event -> fish.kindOf(event) != null
                        && event.caught().rarity().ordinal() >= SIZE_RARITY.ordinal())
                .shownAs(Material.SALMON));
        types.register(quest(ctx, "fish_variety", event -> fish.kindOf(event) != null)
                .distinctBy(fish::kindOf)
                .cappedAt(fish::count)
                .shownAs(Material.TROPICAL_FISH));
        types.register(quest(ctx, "fish_treasure", event -> isRune(runes, event))
                .shownAs(Material.HEART_OF_THE_SEA));
    }

    private static boolean isRune(RuneRegistry runes, JobActionEvent event) {
        Catch caught = event.caught();
        return caught != null && runes.of(caught.item()).isPresent();
    }

    /** A Quest Type with its base size from {@code quests.fishing-sizes.<id>} in config.yml. */
    private static QuestType quest(RuneContext ctx, String id, QuestObjective objective) {
        String path = "quests.fishing-sizes." + id;
        if (!ctx.plugin().getConfig().isInt(path)) {
            throw new IllegalStateException("Missing config.yml key: " + path);
        }
        return new QuestType(id, FishingJobModule.FISHING, ctx.plugin().getConfig().getInt(path), objective);
    }

    /**
     * The kinds of fish that exist. The 5 sizes of a fish are one kind. The loot is read when used: other modules add
     * their fish after this one.
     */
    private record FishKinds(FishingLoot loot, SizedFish sized, ItemRegistry items) {

        private String kind(String itemId) {
            return sized.of(itemId).map(SizedFish.Fish::kind).orElse(itemId);
        }

        private Set<String> all() {
            return loot.entries(FishingLoot.Kind.FISH).stream()
                    .map(entry -> entry.reward() instanceof ItemReward item ? kind(item.itemId()) : null)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
        }

        int count() {
            return all().size();
        }

        /** The kind of the fish caught, or null when the action is not the catch of a fish. */
        String kindOf(JobActionEvent event) {
            Catch caught = event.caught();
            if (caught == null) {
                return null;
            }
            return items.of(caught.item())
                    .map(RuneItem::id)
                    .map(this::kind)
                    .filter(all()::contains)
                    .orElse(null);
        }
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                QuestsModule.class,
                FishingJobModule.class,
                ItemsModule.class,
                RunesModule.class,
                FishingLootModule.class,
                SizedFishModule.class);
    }
}

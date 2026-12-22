package com.alfgoto.rune.content.rewards;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.FishingLootModule;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemReward;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/**
 * The raw fish of the Nether family (docs/jobs/fishing.md, "Fish"): the only fish that come from lava, and they come
 * from nowhere else.
 */
@AutoService(RuneModule.class)
public final class NetherFishModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FishingLootModule.class, ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FishingLoot loot = ctx.get(FishingLoot.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        fish(loot, items, "magma_fish", 60);
        fish(loot, items, "ghostray", 25);
        fish(loot, items, "bone_pike", 15);
    }

    private static void fish(FishingLoot loot, ItemRegistry items, String id, double weight) {
        // Paper base: a raw fish cannot be eaten, nor cooked into a vanilla fish.
        items.register(new RuneItem(id, Rarity.COMMON, Material.PAPER, id));
        loot.add(
                FishingLoot.Kind.FISH,
                new ItemReward(items, id, 1, 1),
                weight,
                Rarity.COMMON,
                Set.of(SpotFamily.NETHER));
    }
}

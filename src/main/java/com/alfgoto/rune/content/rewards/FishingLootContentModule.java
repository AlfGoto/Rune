package com.alfgoto.rune.content.rewards;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.FishingLoot.Kind;
import com.alfgoto.rune.gameplay.fishing.FishingLootModule;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemReward;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.MaterialReward;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RuneReward;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/**
 * The starting content of the fishing loot (docs/jobs/fishing.md, "Loot"): fish, useful items, Runes and junk, and the
 * old boot. The odds of each kind and of each Rune Rarity are in {@code config/fishing.yml}.
 */
@AutoService(RuneModule.class)
public final class FishingLootContentModule implements RuneModule {

    public static final String OLD_BOOT = "old_boot";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FishingLootModule.class, ItemsModule.class, RunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FishingLoot loot = ctx.get(FishingLoot.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        RuneRegistry runes = ctx.get(RuneRegistry.class);
        // Paper base: a boot nobody can wear (vanilla armor is Locked Gear).
        items.register(new RuneItem(OLD_BOOT, Rarity.COMMON, Material.PAPER, OLD_BOOT));

        // The vanilla odds. Sizes (and their Rarities) come with their own ticket. Lava has its own fish
        // (NetherFishModule).
        waterFish(loot, Material.COD, 60);
        waterFish(loot, Material.SALMON, 25);
        waterFish(loot, Material.PUFFERFISH, 13);
        waterFish(loot, Material.TROPICAL_FISH, 2);

        vanilla(loot, Kind.USEFUL, Material.PRISMARINE_SHARD, 2, 5, Rarity.COMMON, 22);
        vanilla(loot, Kind.USEFUL, Material.AMETHYST_SHARD, 2, 4, Rarity.COMMON, 18);
        vanilla(loot, Kind.USEFUL, Material.NAUTILUS_SHELL, 1, 1, Rarity.UNCOMMON, 16);
        vanilla(loot, Kind.USEFUL, Material.NAME_TAG, 1, 1, Rarity.UNCOMMON, 14);
        vanilla(loot, Kind.USEFUL, Material.GOLD_INGOT, 1, 3, Rarity.UNCOMMON, 12);
        vanilla(loot, Kind.USEFUL, Material.SADDLE, 1, 1, Rarity.UNCOMMON, 10);
        vanilla(loot, Kind.USEFUL, Material.DIAMOND, 1, 2, Rarity.RARE, 6);
        // Read when rolled: the Repair Kit is registered by its own module.
        loot.add(Kind.USEFUL, new ItemReward(items, "repair_kit", 1, 1), 4, Rarity.RARE);

        for (Rarity rarity : Rarity.values()) {
            double odds = ctx.plugin().getConfig().getDouble("fishing.loot.rune-odds." + rarity.id());
            if (odds > 0) {
                loot.add(Kind.RUNES, RuneReward.anyJob(runes, ctx.config(), rarity), odds, rarity);
            }
        }

        loot.add(Kind.JUNK, new ItemReward(items, OLD_BOOT, 1, 1), 30, Rarity.COMMON);
        vanilla(loot, Kind.JUNK, Material.STICK, 1, 3, Rarity.COMMON, 25);
        vanilla(loot, Kind.JUNK, Material.BONE, 1, 2, Rarity.COMMON, 20);
        vanilla(loot, Kind.JUNK, Material.STRING, 1, 2, Rarity.COMMON, 20);
        vanilla(loot, Kind.JUNK, Material.BOWL, 1, 1, Rarity.COMMON, 5);
    }

    private static void waterFish(FishingLoot loot, Material material, double weight) {
        loot.add(
                Kind.FISH,
                new MaterialReward(material, 1, 1, Rarity.COMMON),
                weight,
                Rarity.COMMON,
                Set.of(SpotFamily.OCEAN, SpotFamily.CAVE));
    }

    private static void vanilla(
            FishingLoot loot, Kind kind, Material material, int min, int max, Rarity rarity, double weight) {
        loot.add(kind, new MaterialReward(material, min, max, rarity), weight, rarity);
    }
}

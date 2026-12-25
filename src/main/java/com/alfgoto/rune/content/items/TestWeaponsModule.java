package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Hidden test weapons: a Common sword, dagger and bow, and an Uncommon crossbow. They use vanilla models until the
 * weapon textures are in the pack.
 */
@AutoService(RuneModule.class)
public final class TestWeaponsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        // 2 slots and Capacity 11: room for Turret rank 1 (3) + Wither (8) when testing them together.
        items.register(RuneItem.tool("test_sword", Rarity.COMMON, ToolKind.SWORD, "test_sword", new ToolSpec(0, null, null, 2, 11, null)));
        // Capacity 12: holds Flying Sword at every Rank (8 to 12).
        items.register(RuneItem.tool("test_sword_big", Rarity.COMMON, ToolKind.SWORD, "test_sword", new ToolSpec(0, null, null, null, 12, null)));
        // 4 slots and Capacity 19: Veinstrike (8) + Boomerang (5) + Blade Orbit rank 2 (3) + Multishot (3).
        items.register(RuneItem.tool("test_sword_combo", Rarity.COMMON, ToolKind.SWORD, "test_sword", new ToolSpec(0, null, null, 4, 19, null)));
        items.register(RuneItem.tool("test_dagger", Rarity.COMMON, ToolKind.DAGGER, "test_dagger", ToolSpec.DEFAULT));
        // 2 slots and Capacity 12: room for Laser (5) + Multishot (4), or Homing (8) + Multishot rank 2 (4).
        items.register(RuneItem.tool("test_bow", Rarity.COMMON, ToolKind.BOW, "test_bow", new ToolSpec(0, null, null, 2, 12, null)));
        // Crossbows start at Uncommon (docs/jobs/combat-archery.md): bolts of 10.
        items.register(
                RuneItem.tool("test_crossbow", Rarity.UNCOMMON, ToolKind.CROSSBOW, "test_crossbow", ToolSpec.DEFAULT));
    }
}

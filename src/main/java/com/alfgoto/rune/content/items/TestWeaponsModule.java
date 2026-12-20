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
 * Hidden test weapons: a Common sword and a Common dagger (stone tier). They use vanilla sword models until the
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
        items.register(RuneItem.tool("test_sword", Rarity.COMMON, ToolKind.SWORD, "test_sword", ToolSpec.DEFAULT));
        items.register(RuneItem.tool("test_dagger", Rarity.COMMON, ToolKind.DAGGER, "test_dagger", ToolSpec.DEFAULT));
    }
}

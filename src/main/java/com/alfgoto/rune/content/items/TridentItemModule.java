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
 * The Trident (docs/jobs/combat-archery/trident.md): one Rare sword-like weapon with the vanilla look, no recipe and no
 * Upgrade line. It comes from loot ({@link TridentLootListener}).
 */
@AutoService(RuneModule.class)
public final class TridentItemModule implements RuneModule {

    static final String ID = "trident";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        // The Trait has no binding: it only says that Loyalty is built in (the thrown entity gets it).
        RuneItem trident = items.register(RuneItem.tool(
                ID, Rarity.RARE, ToolKind.TRIDENT, "minecraft:trident", ToolSpec.DEFAULT.withTrait(ID, 0)));
        ctx.listen(new TridentLootListener(
                stack -> items.of(stack).isPresent(), () -> items.create(trident, 1)));
    }
}

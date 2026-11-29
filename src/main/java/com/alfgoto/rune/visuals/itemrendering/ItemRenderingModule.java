package com.alfgoto.rune.visuals.itemrendering;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.visuals.lore.LoreLines;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Item Rendering: hooks the renderer into the ItemRegistry so items draw themselves. */
@AutoService(RuneModule.class)
public final class ItemRenderingModule implements RuneModule {

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.addRedrawer(new ItemRenderer(
                        ctx.get(RuneRegistry.class), items::toolStats, ctx.get(ToolMastery.class)::status)
                .withArmor(items::armorStats)
                .withBlueprints(ctx.get(Blueprints.class)::idOf));
        // Content modules fill the Rune registry after this one: check the descriptions once all are enabled.
        RuneRegistry runes = ctx.get(RuneRegistry.class);
        ctx.plugin().getServer().getScheduler().runTask(ctx.plugin(), () -> {
            for (String error : LoreLines.validate(runes.all())) {
                ctx.logger().severe(error);
            }
            for (String error : LoreLines.validateTraits(items.all())) {
                ctx.logger().severe(error);
            }
        });
        items.addRedrawer(new RuneModelRenderer(ctx.get(RuneRegistry.class)));
        items.addRedrawer(new BlueprintModelRenderer(ctx.get(Blueprints.class)::idOf));
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, BlueprintsModule.class);
    }
}

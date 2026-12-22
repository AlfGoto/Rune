package com.alfgoto.rune.visuals.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.fishing.FishSize;
import com.alfgoto.rune.gameplay.fishing.SizedFish;
import com.alfgoto.rune.gameplay.fishing.SizedFishModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.text.Text;
import com.alfgoto.rune.visuals.itemrendering.ItemRenderingModule;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.ItemStack;

/**
 * The tooltip of a sized fish: its Rarity, then its size. It runs after {@code ItemRenderer}, which draws the name in
 * the Rarity colour, and replaces its lore.
 */
@AutoService(RuneModule.class)
public final class FishLoreModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, ItemRenderingModule.class, SizedFishModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        SizedFish fish = ctx.get(SizedFish.class);
        ctx.get(ItemRegistry.class).addRedrawer((stack, item) ->
                fish.of(item.id()).ifPresent(found -> draw(stack, item, found.size())));
    }

    private static void draw(ItemStack stack, RuneItem item, FishSize size) {
        Component name = Text.translatable(size.translationKey(), size.englishName()).color(NamedTextColor.WHITE);
        stack.editMeta(meta -> meta.lore(List.of(
                Text.rarityLine(item.rarity()).decoration(TextDecoration.ITALIC, false),
                Text.translatable("rune.item.lore.fish_size", "Size: %s", name)
                        .color(NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false))));
    }
}

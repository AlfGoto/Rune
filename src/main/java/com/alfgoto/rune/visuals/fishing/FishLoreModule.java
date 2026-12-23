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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.ItemStack;

/**
 * The tooltip of a sized fish: its Rarity, then its size, and for a cooked one the effect, level and duration it gives.
 * It runs after {@code ItemRenderer}, which draws the name in the Rarity colour, and replaces its lore.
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
        ctx.get(ItemRegistry.class).addRedrawer((stack, item) -> {
            fish.of(item.id()).ifPresent(found -> draw(stack, sizeLines(item, found.size())));
            fish.cookedOf(item.id()).ifPresent(found -> {
                List<Component> lore = new ArrayList<>(sizeLines(item, found.size()));
                lore.add(line(Text.translatable("rune.item.lore.cooked_fish", "When eaten:")
                        .color(NamedTextColor.GRAY)));
                lore.add(line(effectLine(fish.meal(found))));
                draw(stack, lore);
            });
        });
    }

    private static void draw(ItemStack stack, List<Component> lore) {
        stack.editMeta(meta -> meta.lore(lore));
    }

    private static List<Component> sizeLines(RuneItem item, FishSize size) {
        Component name = Text.translatable(size.translationKey(), size.englishName()).color(NamedTextColor.WHITE);
        return List.of(
                line(Text.rarityLine(item.rarity())),
                line(Text.translatable("rune.item.lore.fish_size", "Size: %s", name).color(NamedTextColor.GRAY)));
    }

    /** E.g. "Speed II (2:00)", like a vanilla potion. The effect name and level are vanilla translations. */
    private static Component effectLine(SizedFish.Meal meal) {
        Component text = Component.translatable(
                meal.effect().translationKey(), englishName(meal.effect().getKey().getKey()));
        if (meal.hasLevels()) {
            text = text.append(Component.space())
                    .append(Component.translatable("enchantment.level." + meal.level(), "I".repeat(meal.level())));
        }
        String time = String.format(Locale.ROOT, " (%d:%02d)", meal.seconds() / 60, meal.seconds() % 60);
        return text.append(Component.text(time)).color(NamedTextColor.BLUE);
    }

    /** {@code water_breathing} becomes {@code Water Breathing}. */
    private static String englishName(String id) {
        return Arrays.stream(id.split("_"))
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    private static Component line(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }
}

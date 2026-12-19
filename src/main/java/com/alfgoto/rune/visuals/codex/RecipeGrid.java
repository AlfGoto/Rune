package com.alfgoto.rune.visuals.codex;

import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.text.Glyphs;
import com.alfgoto.rune.text.Text;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * A crafting recipe as tooltip lines: the 3×3 grid (one line per row), then "→ result". A cell is the item's
 * glyph when it has one (every Rune item), else its name in brackets (vanilla items have no glyph yet).
 */
final class RecipeGrid {

    private RecipeGrid() {}

    /** The lore lines of {@code recipe}: always 3 grid rows, a smaller shape sits at the top left. */
    static List<Component> lines(CraftingRecipe recipe, ItemRegistry items) {
        List<Component> lines = new ArrayList<>();
        for (int row = 0; row < 3; row++) {
            String shape = row < recipe.shape().size() ? recipe.shape().get(row) : "";
            Component line = Component.empty();
            for (int col = 0; col < 3; col++) {
                char c = col < shape.length() ? shape.charAt(col) : ' ';
                Ingredient ingredient = c == ' ' ? null : recipe.ingredients().get(c);
                line = line.append(cell(ingredient, items));
            }
            lines.add(CodexMenus.plain(line));
        }
        RuneItem result = items.find(recipe.result()).orElse(null);
        Component name = result == null
                ? Component.text(recipe.result())
                : Component.translatable(result.translationKey(), result.fallbackName());
        Component out = Text.translatable("rune.menu.job_page.result", "→ %s", name.color(NamedTextColor.GRAY))
                .color(NamedTextColor.DARK_GRAY);
        if (recipe.amount() > 1) {
            out = out.append(Text.translatable(
                            "rune.menu.job_page.amount", " x%s", Component.text(recipe.amount()))
                    .color(NamedTextColor.GRAY));
        }
        lines.add(CodexMenus.plain(out));
        return lines;
    }

    /** One cell: the glyph and a space, "[Name]" when the item has no glyph, a dim dash when empty. */
    private static Component cell(Ingredient ingredient, ItemRegistry items) {
        if (ingredient == null) {
            return Component.text("- ", NamedTextColor.DARK_GRAY);
        }
        if (ingredient.isRune()) {
            Component glyph = Glyphs.item(ingredient.itemId()).orElse(null);
            if (glyph != null) {
                return glyph.append(Component.space());
            }
            RuneItem item = items.find(ingredient.itemId()).orElse(null);
            Component name = item == null
                    ? Component.text(ingredient.itemId())
                    : Component.translatable(item.translationKey(), item.fallbackName());
            return bracketed(name);
        }
        return bracketed(Component.translatable(ingredient.material().translationKey()));
    }

    private static Component bracketed(Component name) {
        return Component.text("[", NamedTextColor.GRAY)
                .append(name.color(NamedTextColor.GRAY))
                .append(Component.text("] ", NamedTextColor.GRAY));
    }
}

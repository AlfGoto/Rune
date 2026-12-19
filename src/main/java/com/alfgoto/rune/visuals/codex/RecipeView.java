package com.alfgoto.rune.visuals.codex;

import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.text.Text;
import com.alfgoto.rune.visuals.menu.Button;
import com.alfgoto.rune.visuals.menu.Menu;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

/**
 * A recipe shown in a vanilla crafting table window: the real ingredients in the 3×3 grid (slots 1 to 9), the
 * result in slot 0. It is a {@link Menu}, so every click and drag is cancelled (nothing is taken, placed or
 * crafted, shift-click and number keys included). Closing it reopens {@code parent} ({@link RecipeViewListener}).
 * Clicking an ingredient that has a Rune recipe opens it in a new view whose parent is this one: the parents are
 * the back stack (Esc goes back one step, the first view goes back to the Job page), freed when the flow ends.
 */
final class RecipeView extends Menu {

    static final int RESULT_SLOT = 0;
    static final int FIRST_GRID_SLOT = 1;

    /** {@code recipes} gives the Rune recipe that makes an item id, whatever the Job Level (empty for none). */
    RecipeView(
            CraftingRecipe recipe,
            ItemRegistry items,
            Function<String, Optional<CraftingRecipe>> recipes,
            Menu parent) {
        super(title(recipe, items), InventoryType.WORKBENCH, parent);
        for (int row = 0; row < recipe.shape().size(); row++) {
            String shape = recipe.shape().get(row);
            for (int col = 0; col < shape.length(); col++) {
                if (shape.charAt(col) == ' ') {
                    continue;
                }
                Ingredient ingredient = recipe.ingredients().get(shape.charAt(col));
                ItemStack stack = stack(ingredient, items);
                if (stack == null) {
                    continue;
                }
                int slot = FIRST_GRID_SLOT + row * 3 + col;
                Optional<CraftingRecipe> inner =
                        ingredient.isRune() ? recipes.apply(ingredient.itemId()) : Optional.empty();
                if (inner.isEmpty()) {
                    set(slot, new Button(stack, p -> {}));
                    continue;
                }
                stack.editMeta(meta -> {
                    List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
                    lore.add(CodexMenus.plain(Text.translatable("rune.menu.recipe.hint", "Click to see the recipe")
                            .color(NamedTextColor.GREEN)));
                    meta.lore(lore);
                });
                set(slot, new Button(stack, p -> new RecipeView(inner.get(), items, recipes, this).open(p)));
            }
        }
        items.find(recipe.result())
                .ifPresent(result -> set(RESULT_SLOT, new Button(items.create(result, recipe.amount()), p -> {})));
    }

    private static Component title(CraftingRecipe recipe, ItemRegistry items) {
        Component name = items.find(recipe.result())
                .<Component>map(item -> Component.translatable(item.translationKey(), item.fallbackName()))
                .orElse(Component.text(recipe.result()));
        return Text.translatable("rune.menu.recipe.title", "Recipe: %s", name);
    }

    /** The real item of an ingredient: a Rune item built by the registry, or the vanilla material. */
    private static ItemStack stack(Ingredient ingredient, ItemRegistry items) {
        if (!ingredient.isRune()) {
            return new ItemStack(ingredient.material());
        }
        return items.find(ingredient.itemId()).map(item -> items.create(item, 1)).orElse(null);
    }
}

package com.alfgoto.rune.visuals.codex;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobUnlocks;
import com.alfgoto.rune.gameplay.jobs.Unlock;
import com.alfgoto.rune.gameplay.jobs.UnlockNode;
import com.alfgoto.rune.text.Text;
import com.alfgoto.rune.visuals.menu.Button;
import com.alfgoto.rune.visuals.menu.Menu;
import com.alfgoto.rune.visuals.menu.MenuBackground;
import com.alfgoto.rune.visuals.menu.MenuCanvas;
import com.alfgoto.rune.visuals.menu.MenuCanvas.Align;
import com.alfgoto.rune.visuals.menu.MenuCanvas.Bar;
import com.alfgoto.rune.visuals.menu.MenuFont;
import com.alfgoto.rune.visuals.menu.MenuImage;
import com.alfgoto.rune.visuals.menu.MenuStrings;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The Job page of the Rune Codex: one row per unlocked item (recipe or Blueprint, never a Milestone Cache), 4
 * rows per page, sorted by Job Level. Hovering a row shows the item's own tooltip plus its Job Level;
 * clicking it opens the recipe ({@link RecipeView}). The rows come from
 * {@code JobUnlocks}, the same list as the Unlock Tree and the wiki.
 * Layout positions match {@code tools/texture-gen/v3/menus.py} ("Codex Job page").
 */
final class JobPageMenu extends Menu {

    static final int ICON_SLOT = 0;

    /** First slot (the level plaque) of each row; the unlock's item sits in the next slot. */
    static final int[] ROW_SLOTS = {9, 18, 27, 36};

    static final int BACK_SLOT = 45;
    static final int PREVIOUS_SLOT = 52;
    static final int NEXT_SLOT = 53;

    private static final int RIBBON_X = 155;

    private final Player player;
    private final CodexMenus menus;
    private final ItemRegistry items;
    private final Job job;
    private final List<Row> rows;
    private int page;

    JobPageMenu(Player player, Menu parent, CodexMenus menus, ItemRegistry items, Job job, List<UnlockNode> nodes) {
        super(Component.empty(), MenuBackground.ROWS, parent);
        this.player = player;
        this.menus = menus;
        this.items = items;
        this.job = job;
        List<Row> flat = new ArrayList<>();
        for (UnlockNode node : JobUnlocks.withoutCaches(nodes)) {
            for (Unlock unlock : node.unlocks()) {
                flat.add(new Row(node.level(), unlock));
            }
        }
        this.rows = List.copyOf(flat);
        draw();
    }

    @Override
    protected int backSlot() {
        return BACK_SLOT;
    }

    @Override
    protected Button backButton() {
        return Button.invisible(Text.translatable("rune.menu.back", "Back").color(NamedTextColor.YELLOW), List.of(),
                this::back);
    }

    int pageCount() {
        return Math.max(1, (rows.size() + ROW_SLOTS.length - 1) / ROW_SLOTS.length);
    }

    int page() {
        return page;
    }

    void setPage(int page) {
        this.page = Math.max(0, Math.min(page, pageCount() - 1));
        draw();
    }

    private void draw() {
        clear();
        UUID id = player.getUniqueId();
        MenuStrings text = MenuStrings.of(player);
        JobProgress progress = menus.progress();
        int level = progress.jobLevel(id, job);

        MenuCanvas canvas = MenuCanvas.on(MenuBackground.CODEX_JOB)
                .text(28, 8, text.get(job.translationKey(), job.fallbackName()), CodexMenus.INK, MenuFont.NORMAL,
                        Align.LEFT, 120)
                .text(28, 19, text.get("rune.menu.jobs.level", "Level %s", level), CodexMenus.LEVEL_BLUE,
                        MenuFont.SMALL, Align.LEFT, 120)
                .bar(29, 28, 117, CodexMenus.share(progress.jobXp(id, job), progress.jobCurve(), level), Bar.GREEN);
        MenuImage ribbon = MenuImage.ribbon(job.id());
        if (ribbon != null) {
            canvas.image(ribbon, RIBBON_X);
        }

        Component jobName = CodexMenus.plain(
                Component.translatable(job.translationKey(), job.fallbackName()).color(NamedTextColor.GOLD));
        List<Component> jobLore = menus.jobLore(id, job);
        ItemStack icon = new ItemStack(JobsMenu.icon(job));
        icon.editMeta(meta -> {
            meta.displayName(jobName);
            meta.lore(jobLore);
        });
        set(ICON_SLOT, new Button(icon, p -> {}));

        int from = page * ROW_SLOTS.length;
        for (int r = 0; r < ROW_SLOTS.length && from + r < rows.size(); r++) {
            row(canvas, text, rows.get(from + r), ROW_SLOTS[r], level);
        }
        if (rows.isEmpty()) {
            canvas.lines(88, 60, 10, 3, text.get("rune.menu.job_page.empty", "Nothing to unlock yet."),
                    CodexMenus.INK_LIGHT, MenuFont.NORMAL, Align.CENTER, 140);
        }

        if (page > 0) {
            canvas.image(MenuImage.JOBS_PREVIOUS, 7 + 18 * (PREVIOUS_SLOT % 9));
            set(PREVIOUS_SLOT, Button.invisible(Text.translatable("rune.menu.previous", "Previous page")
                    .color(NamedTextColor.YELLOW), List.of(), p -> setPage(page - 1)));
        }
        if (page < pageCount() - 1) {
            canvas.image(MenuImage.JOBS_NEXT, 7 + 18 * (NEXT_SLOT % 9));
            set(NEXT_SLOT, Button.invisible(Text.translatable("rune.menu.next", "Next page")
                    .color(NamedTextColor.YELLOW), List.of(), p -> setPage(page + 1)));
        }
        retitle(canvas.build());
    }

    /** One unlocked item and the Job Level that unlocks it. */
    private record Row(int level, Unlock unlock) {}

    private void row(MenuCanvas canvas, MenuStrings text, Row row, int first, int jobLevel) {
        int y0 = 17 + 18 * (first / 9);
        Unlock unlock = row.unlock();
        boolean reached = jobLevel >= row.level();
        canvas.text(16, y0 + 5, String.valueOf(row.level()),
                        reached ? CodexMenus.CHAPTER_VALUE : NamedTextColor.GRAY, MenuFont.SMALL, Align.CENTER, 14)
                .text(46, y0 + 5, label(text, unlock), reached ? CodexMenus.INK : CodexMenus.INK_LIGHT,
                        MenuFont.NORMAL, Align.LEFT, 118);

        ItemStack item = items.create(unlock.icon(), 1);
        boolean hasRecipe = unlock.recipe() != null;
        Component hint = CodexMenus.plain(Text.translatable(
                        hasRecipe ? "rune.menu.job_page.hint" : "rune.menu.job_page.level",
                        hasRecipe ? "Lv %s \u00b7 Click to see the recipe" : "Lv %s",
                        Component.text(row.level()))
                .color(reached ? NamedTextColor.GREEN : NamedTextColor.GRAY));
        item.editMeta(meta -> {
            List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
            lore.add(hint);
            meta.lore(lore);
        });
        Consumer<Player> click = hasRecipe ? p -> new RecipeView(unlock.recipe(), items, menus::recipeOf, this).open(p) : p -> {};
        // The rest of the row shows the same tooltip over the drawn plaque and name, with no icon.
        ItemStack blank = item.clone();
        blank.editMeta(meta -> meta.setItemModel(Button.BLANK));
        Button rest = new Button(blank, click);
        for (int col = 0; col < 9; col++) {
            set(first + col, rest);
        }
        set(first + 1, new Button(item, click));
    }

    /** The unlocked item's name in the player's language, as plain text for the drawn row ("Blueprint: X" for a Blueprint). */
    private static String label(MenuStrings text, Unlock unlock) {
        String name = unlock.name() instanceof TranslatableComponent t
                ? text.get(t.key(), t.fallback() == null ? t.key() : t.fallback())
                : PlainTextComponentSerializer.plainText().serialize(unlock.name());
        return unlock.kind() == Unlock.Kind.BLUEPRINT
                ? text.get(unlock.kind().lineKey(), unlock.kind().lineFallback(), name)
                : name;
    }
}

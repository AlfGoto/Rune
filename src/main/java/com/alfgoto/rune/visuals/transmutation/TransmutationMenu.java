package com.alfgoto.rune.visuals.transmutation;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.Transmutation;
import com.alfgoto.rune.text.Text;
import com.alfgoto.rune.visuals.menu.Button;
import com.alfgoto.rune.visuals.menu.Menu;
import com.alfgoto.rune.visuals.menu.MenuBackground;
import com.alfgoto.rune.visuals.menu.MenuCanvas;
import com.alfgoto.rune.visuals.menu.MenuCanvas.Align;
import com.alfgoto.rune.visuals.menu.MenuFont;
import com.alfgoto.rune.visuals.menu.MenuImage;
import com.alfgoto.rune.visuals.menu.MenuStrings;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The Transmutation menu (D22, D23; docs/art-direction.md, "Transmutation menu"): 3 inputs and 1 output.
 * Clicking a Rune in the player's inventory picks it for the first empty input; clicking an input un-picks it.
 * Nothing leaves the inventory until Transmute: the picks are only a list, so closing, quitting or a full
 * inventory can never lose a Rune. Transmute checks the 3 Runes are still there, takes one of each, and gives the
 * result (it drops at the player's feet if the inventory is full). The rule is {@link Transmutation}.
 */
final class TransmutationMenu extends Menu {

    static final int[] INPUT_SLOTS = {10, 20, 28};
    static final int OUTPUT_SLOT = 25;
    static final int[] BUTTON_SLOTS = {39, 40, 41};
    static final String EFFECT_ID = "transmutation";

    private static final TextColor TITLE = TextColor.color(225, 200, 255);
    private static final TextColor HINT = TextColor.color(200, 190, 220);

    private record Pick(Rune rune, int rank) {}

    private final Player player;
    private final RuneRegistry runes;
    private final RandomGenerator random;
    private final List<Pick> picks = new ArrayList<>();
    private ItemStack lastResult;

    TransmutationMenu(Player player, RuneRegistry runes, RandomGenerator random) {
        super(Component.empty(), MenuBackground.ROWS);
        this.player = player;
        this.runes = runes;
        this.random = random;
        draw();
    }

    @Override
    protected void clickPlayerInventory(Player clicker, ItemStack clicked) {
        Optional<Rune> found = clicked == null ? Optional.empty() : runes.of(clicked);
        if (found.isEmpty()) {
            return;
        }
        Rune rune = found.get();
        if (rune.isTest() || !runes.obtainable().contains(rune)) {
            say("rune.menu.transmutation.not_allowed", "This Rune cannot be transmuted.");
        } else if (picks.size() >= Transmutation.INPUTS) {
            say("rune.menu.transmutation.full", "The 3 inputs are full. Click an input to take its Rune back.");
        } else if (picks.stream().anyMatch(pick -> pick.rune() == rune)) {
            say("rune.menu.transmutation.duplicate", "The 3 Runes must be different.");
        } else if (!picks.isEmpty() && picks.get(0).rune().rarity() != rune.rarity()) {
            say("rune.menu.transmutation.rarity", "The 3 Runes must have the same Rarity.");
        } else {
            picks.add(new Pick(rune, shownRank(rune, runes.rankOf(clicked))));
            lastResult = null;
        }
        draw();
    }

    private void unpick(int index) {
        if (index < picks.size()) {
            picks.remove(index);
            lastResult = null;
        }
        draw();
    }

    private boolean valid() {
        return Transmutation.isValid(inputs());
    }

    private List<Transmutation.Input> inputs() {
        return picks.stream()
                .map(pick -> new Transmutation.Input(Transmutation.Entry.of(pick.rune()), pick.rank()))
                .toList();
    }

    private void transmute() {
        if (!valid()) {
            say("rune.menu.transmutation.invalid", "Put in 3 different Runes of the same Rarity.");
            draw();
            return;
        }
        int[] slots = new int[picks.size()];
        for (int i = 0; i < picks.size(); i++) {
            slots[i] = find(picks.get(i));
            if (slots[i] < 0) {
                picks.remove(i); // gone from the inventory: nothing is taken
                say("rune.menu.transmutation.missing", "A Rune is no longer in your inventory.");
                draw();
                return;
            }
        }
        List<Transmutation.Entry> pool = runes.obtainable().stream().map(Transmutation.Entry::of).toList();
        Optional<Transmutation.Result> result = Transmutation.transmute(inputs(), pool, random);
        if (result.isEmpty()) {
            say("rune.menu.transmutation.no_result", "No other Rune of this Rarity can come out.");
            draw();
            return;
        }
        for (int slot : slots) {
            ItemStack stack = player.getInventory().getItem(slot);
            stack.setAmount(stack.getAmount() - 1);
            player.getInventory().setItem(slot, stack.getAmount() <= 0 ? null : stack);
        }
        Rune rune = runes.get(result.get().rune().id());
        ItemStack output = runes.create(rune, result.get().rank());
        player.getInventory()
                .addItem(output.clone())
                .values()
                .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        picks.clear();
        lastResult = output;
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1f, 1f);
        EffectUsedEvent.fire(player, EFFECT_ID, player.getLocation(), List.of(), 0);
        draw();
    }

    /** The inventory slot holding one of this pick (same Rune and Rank), or -1. */
    private int find(Pick pick) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack stack = contents[i];
            if (stack != null
                    && runes.of(stack).filter(r -> r == pick.rune()).isPresent()
                    && shownRank(pick.rune(), runes.rankOf(stack)) == pick.rank()) {
                return i;
            }
        }
        return -1;
    }

    private void draw() {
        clear();
        MenuStrings text = MenuStrings.of(player);
        for (int i = 0; i < INPUT_SLOTS.length; i++) {
            int index = i;
            if (i < picks.size()) {
                Pick pick = picks.get(i);
                ItemStack icon = runes.create(pick.rune(), pick.rank());
                icon.editMeta(meta -> {
                    List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
                    lore.add(Component.empty());
                    lore.add(Text.translatable("rune.menu.transmutation.click_remove", "Click to take it back")
                            .color(NamedTextColor.YELLOW)
                            .decoration(TextDecoration.ITALIC, false));
                    meta.lore(lore);
                });
                set(INPUT_SLOTS[i], new Button(icon, p -> unpick(index)));
            } else {
                set(INPUT_SLOTS[i], empty(Text.translatable("rune.menu.transmutation.input", "Input")));
            }
        }
        if (lastResult != null) {
            set(OUTPUT_SLOT, new Button(lastResult.clone(), p -> {}));
        } else {
            set(OUTPUT_SLOT, empty(Text.translatable("rune.menu.transmutation.output", "Result")));
        }
        Button transmute = Button.invisible(
                Text.translatable("rune.menu.transmutation.button", "Transmute")
                        .color(valid() ? NamedTextColor.GREEN : NamedTextColor.GRAY),
                List.of(),
                p -> transmute());
        for (int slot : BUTTON_SLOTS) {
            set(slot, transmute);
        }
        MenuCanvas canvas = MenuCanvas.on(MenuBackground.TRANSMUTATION);
        if (valid()) {
            canvas.image(MenuImage.TRANSMUTATION_GLOW, 59);
        }
        canvas.text(88, 6, text.get("rune.menu.transmutation.title", "Transmutation"), TITLE, MenuFont.SHADOW,
                Align.CENTER, 140);
        canvas.text(88, 95, text.get("rune.menu.transmutation.button", "Transmute"),
                valid() ? NamedTextColor.WHITE : NamedTextColor.GRAY, MenuFont.SHADOW, Align.CENTER, 50);
        canvas.text(88, 114, hint(text), HINT, MenuFont.SHADOW, Align.CENTER, 150);
        retitle(canvas.build());
    }

    private String hint(MenuStrings text) {
        if (lastResult != null) {
            return text.get("rune.menu.transmutation.hint_done", "Done! The Rune is in your inventory.");
        }
        if (valid()) {
            return text.get("rune.menu.transmutation.hint_ready", "Ready: click Transmute.");
        }
        return text.get(
                "rune.menu.transmutation.hint", "Click 3 different Runes of the same Rarity in your inventory.");
    }

    private static Button empty(Component name) {
        return Button.withModel(Button.EMPTY, name.color(NamedTextColor.DARK_GRAY), List.of(), p -> {});
    }

    private void say(String key, String fallback) {
        player.sendMessage(Text.translatable(key, fallback).color(NamedTextColor.RED));
    }

    /** A stored Rank above the Max Rank (changed in code later) is shown as the Max Rank. */
    private static int shownRank(Rune rune, int rank) {
        return rune.maxRank().isPresent() ? Math.min(rank, rune.maxRank().getAsInt()) : rank;
    }
}

package com.alfgoto.rune.visuals.feedback;

import java.util.List;
import java.util.function.BiConsumer;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * A suite of note block notes played over a few ticks: a small melody for an {@link EffectLook}. The notes follow the
 * player, and players near them hear it too.
 */
record NoteSuite(List<Note> notes) {

    /**
     * One note: {@code tick} after the start, and {@code click} = the clicks on a note block (0 to 24, 12 = the middle
     * octave).
     */
    record Note(int tick, Sound sound, int click, float volume) {

        float pitch() {
            return (float) Math.pow(2, (click - 12) / 12.0);
        }
    }

    NoteSuite {
        notes = List.copyOf(notes);
    }

    /** Plays it on the real server. */
    void play(Player player) {
        play(player, (ticks, task) -> Bukkit.getScheduler()
                .runTaskLater(JavaPlugin.getProvidingPlugin(NoteSuite.class), task, ticks));
    }

    /** {@code later} runs a task after some ticks. */
    void play(Player player, BiConsumer<Integer, Runnable> later) {
        for (Note note : notes) {
            Runnable sound = () -> {
                if (player.isOnline()) {
                    player.getWorld().playSound(player.getLocation(), note.sound(), note.volume(), note.pitch());
                }
            };
            if (note.tick() == 0) {
                sound.run();
            } else {
                later.accept(note.tick(), sound);
            }
        }
    }

    /** The tick of the last note. */
    int length() {
        return notes.stream().mapToInt(Note::tick).max().orElse(0);
    }
}

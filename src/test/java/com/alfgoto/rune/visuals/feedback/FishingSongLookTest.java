package com.alfgoto.rune.visuals.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FishingSongLookTest {

    @Test
    void eachRarityHasALongerMelody() {
        assertEquals(1, FishingSongLook.melody(Rarity.COMMON).notes().size());
        List<Rarity> rarities = List.of(Rarity.values());
        for (int i = 1; i < rarities.size(); i++) {
            NoteSuite before = FishingSongLook.melody(rarities.get(i - 1));
            NoteSuite after = FishingSongLook.melody(rarities.get(i));
            assertTrue(after.notes().size() > before.notes().size(), rarities.get(i).id());
            assertTrue(after.length() > before.length(), rarities.get(i).id());
        }
    }

    @Test
    void everyNoteFitsANoteBlock() {
        List<NoteSuite.Note> notes = new ArrayList<>();
        for (Rarity rarity : Rarity.values()) {
            notes.addAll(FishingSongLook.melody(rarity).notes());
        }
        for (NoteSuite.Note note : notes) {
            assertTrue(note.click() >= 0 && note.click() <= 24, note.toString());
            assertTrue(note.pitch() >= 0.5f && note.pitch() <= 2f, note.toString());
        }
    }
}

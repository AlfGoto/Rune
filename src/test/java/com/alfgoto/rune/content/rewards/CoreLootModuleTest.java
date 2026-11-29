package com.alfgoto.rune.content.rewards;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.text.Rarity;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class CoreLootModuleTest {

    private static final Reward ALWAYS = new Reward() {
        @Override
        public boolean available(RollContext context) {
            return true;
        }

        @Override
        public Drop roll(RollContext context, RandomGenerator random) {
            throw new UnsupportedOperationException();
        }
    };

    private final CoreLootModule.JobOnly treetop = new CoreLootModule.JobOnly("woodcutting", ALWAYS);
    private final UUID player = UUID.randomUUID();

    @Test
    void aCacheRollNeverGivesAQuestOnlyReward() {
        assertFalse(treetop.available(new RollContext(player, Rarity.LEGENDARY, "woodcutting")));
        assertFalse(treetop.available(RollContext.of(player, Rarity.LEGENDARY)));
    }

    @Test
    void aQuestRollForTheJobCanGiveIt() {
        assertTrue(treetop.available(RollContext.quest(player, Rarity.LEGENDARY, "woodcutting")));
    }

    @Test
    void aQuestRollForAnotherJobCannot() {
        assertFalse(treetop.available(RollContext.quest(player, Rarity.LEGENDARY, "mining")));
    }
}

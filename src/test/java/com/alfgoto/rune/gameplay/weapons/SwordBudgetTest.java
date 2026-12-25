package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class SwordBudgetTest {

    private static UUID id() {
        return UUID.randomUUID();
    }

    @Test
    void oneOrbitNeverAboveItsLimit() {
        SwordBudget budget = new SwordBudget(new SwordBudget.Limits(8, 100, 100));
        assertEquals(8, budget.grant(id(), id(), 20));
    }

    @Test
    void aPlayerNeverAboveTheirLimit() {
        SwordBudget budget = new SwordBudget(new SwordBudget.Limits(8, 12, 100));
        UUID owner = id();
        assertEquals(8, budget.grant(id(), owner, 8));
        assertEquals(4, budget.grant(id(), owner, 8));
        assertEquals(0, budget.grant(id(), owner, 8));
    }

    @Test
    void theServerNeverAboveItsTotal() {
        SwordBudget budget = new SwordBudget(new SwordBudget.Limits(8, 100, 20));
        for (int i = 0; i < 10; i++) {
            budget.grant(id(), id(), 8);
        }
        assertEquals(20, budget.inAir());
    }

    @Test
    void worstCaseStaysUnderTheCaps() {
        // 4 players, each: a thrown sword + 7 Multishot copies, all with 8 swords.
        SwordBudget budget = new SwordBudget(new SwordBudget.Limits(8, 24, 64));
        UUID[] owners = {id(), id(), id(), id()};
        for (int tick = 0; tick < 3; tick++) {
            for (UUID owner : owners) {
                for (int flight = 0; flight < 8; flight++) {
                    budget.grant(new UUID(owner.getMostSignificantBits(), flight), owner, 8);
                }
            }
        }
        assertEquals(64, budget.inAir());
    }

    @Test
    void anOrbitThatEndsFreesItsSwords() {
        SwordBudget budget = new SwordBudget(new SwordBudget.Limits(8, 100, 8));
        UUID first = id();
        assertEquals(8, budget.grant(first, id(), 8));
        assertEquals(0, budget.grant(id(), id(), 8));
        budget.release(first);
        assertEquals(8, budget.grant(id(), id(), 8));
    }

    @Test
    void anOrbitKeepsItsOwnSwordsWhenAskedAgain() {
        SwordBudget budget = new SwordBudget(new SwordBudget.Limits(8, 100, 8));
        UUID key = id();
        UUID owner = id();
        assertEquals(8, budget.grant(key, owner, 8));
        assertEquals(8, budget.grant(key, owner, 8));
        assertEquals(8, budget.inAir());
    }
}

package com.alfgoto.rune.gameplay.quests;

import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.text.Rarity;
import java.util.function.BiPredicate;

/** Tells whether one Job Action of the Quest's Job counts as 1 progress for a Quest Type. */
@FunctionalInterface
public interface QuestObjective {

    /** Every Job Action counts. */
    QuestObjective ANY = event -> true;

    boolean counts(JobActionEvent event);

    /** Same, for a Quest of this Tier (what the tracker asks). The Tier changes nothing unless {@link #byTier}. */
    default boolean counts(JobActionEvent event, Rarity tier) {
        return counts(event);
    }

    /** Same, for a Quest with this variant (null when its Type has none). Only {@link #byVariant} reads it. */
    default boolean counts(JobActionEvent event, Rarity tier, String variant) {
        return counts(event, tier);
    }

    /**
     * An objective that depends on the variant picked at the draw ({@link QuestType#withVariants}). Asked without
     * a variant, nothing counts.
     */
    static QuestObjective byVariant(BiPredicate<JobActionEvent, String> test) {
        return new QuestObjective() {
            @Override
            public boolean counts(JobActionEvent event) {
                return false;
            }

            @Override
            public boolean counts(JobActionEvent event, Rarity tier, String variant) {
                return variant != null && test.test(event, variant);
            }
        };
    }

    /** An objective that depends on the Quest Tier (Distance). Asked without a Tier, it answers for Common. */
    static QuestObjective byTier(BiPredicate<JobActionEvent, Rarity> test) {
        return new QuestObjective() {
            @Override
            public boolean counts(JobActionEvent event) {
                return counts(event, Rarity.COMMON);
            }

            @Override
            public boolean counts(JobActionEvent event, Rarity tier) {
                return test.test(event, tier);
            }
        };
    }
}

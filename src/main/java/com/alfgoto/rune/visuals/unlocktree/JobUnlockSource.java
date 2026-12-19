package com.alfgoto.rune.visuals.unlocktree;

import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.UnlockNode;
import java.util.List;
import java.util.function.Function;

/**
 * The one provider of a Job's unlock nodes (every node, built with {@code JobUnlocks.build}). The Unlock Tree
 * filters it with {@code JobUnlocks.forTree}; the Codex Job page shows it all. The wiring lives in
 * {@link UnlockTreeModule}, so the two never drift.
 */
public record JobUnlockSource(Function<Job, List<UnlockNode>> nodes) {

    /** Every node of {@code job}, lowest level first. */
    public List<UnlockNode> of(Job job) {
        return nodes.apply(job);
    }
}

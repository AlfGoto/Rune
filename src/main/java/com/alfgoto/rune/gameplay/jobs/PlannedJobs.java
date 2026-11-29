package com.alfgoto.rune.gameplay.jobs;

import java.util.List;

/** Every planned Job id, in the order of docs/design-decisions.md; the ones not registered yet are not playable. */
public final class PlannedJobs {

    public static final List<String> IDS = List.of(
            "mining",
            "excavation",
            "woodcutting",
            "farming",
            "ranching",
            "fishing",
            "combat",
            "archery",
            "smithing",
            "alchemy",
            "adventuring",
            "runesmithing");

    private PlannedJobs() {}
}

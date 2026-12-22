package com.alfgoto.rune.gameplay.agility;

import org.bukkit.configuration.ConfigurationSection;

/**
 * Numbers of the movement XP (docs/jobs/agility.md, "XP"), from {@code config/agility.yml}.
 *
 * @param xpPerBlock Job XP per block moved, the same in every mode
 * @param eventBlocks blocks grouped in one XP gain and one Job Action
 * @param checkTicks ticks between two reads of the positions
 * @param pushGraceTicks ticks after a push during which nothing counts
 * @param maxBlocksPerTick anything faster is a teleport and counts nothing
 */
record MovementSettings(
        double xpPerBlock, int eventBlocks, int checkTicks, int pushGraceTicks, double maxBlocksPerTick) {

    /** Reads the {@code agility} section of the config. */
    static MovementSettings read(ConfigurationSection root) {
        ConfigurationSection section = root.getConfigurationSection("agility");
        if (section == null) {
            throw new IllegalStateException("Missing config section agility");
        }
        return new MovementSettings(
                section.getDouble("xp-per-block"),
                Math.max(1, section.getInt("event-blocks")),
                Math.max(1, section.getInt("check-ticks")),
                Math.max(0, section.getInt("push-grace-ticks")),
                section.getDouble("max-blocks-per-tick"));
    }
}

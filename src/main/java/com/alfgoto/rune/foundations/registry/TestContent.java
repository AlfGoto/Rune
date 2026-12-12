package com.alfgoto.rune.foundations.registry;

/**
 * The one rule for test content: an id starting with {@code test_} is a test Rune, item, recipe or Blueprint.
 * Test content is only given by debug commands. Loot pools, the Cache reel and the recipe book skip it.
 */
public final class TestContent {

    /** Id prefix of all test content. */
    public static final String PREFIX = "test_";

    private TestContent() {}

    public static boolean isTest(String id) {
        return id.startsWith(PREFIX);
    }
}

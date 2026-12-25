/** The five Rarities, lowest first. The one list of the wiki: gear, Quests and Runes all read it. */
export const RARITY_IDS = ["common", "uncommon", "rare", "epic", "legendary"];

/** Cursed is its own tier, outside the five Rarities. Only Runes (and the Cursed Cache) use it. */
export const CURSED_ID = "cursed";

/** The five Rarities, then Cursed: what a Rune can be (filters, gem strip, sorting). */
export const RUNE_RARITY_IDS = [...RARITY_IDS, CURSED_ID];

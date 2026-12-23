# Trident

Decisions taken while building (issue #1024). The Combat & Archery design is in `../combat-archery.md`.

## Rules (Alfred, 2026-12-23)

- **One item:** `trident`, Rare, vanilla look, vanilla damage and Attack Speed. No Upgrade line, no recipe.
- **Every trident a player gets is this one:** Drowned drop, chests, vaults, trial spawners. Never a vanilla or enchanted one. A mob keeps its vanilla trident in hand.
- **Loyalty built in:** a thrown trident always comes back, also from the void. The item has no enchantment.
- **Runes: sword-like only.** No Riptide, Channeling, Impaling or Loyalty Rune. The `TRIDENT` Fit is gone.
- Runes count in melee and thrown. The thrown trident remembers its effects.
- Kills = Combat.
- Active Runes: sneak + right-click.

## Small decisions

- **Numbers:** melee 9, thrown 8, Attack Speed 1.1 (`tools.trident-*`). Durability, slots and Capacity are the Rare ones.
- **Loyalty III** (`trident.loyalty-level`).
- **Handed straight back** (into the inventory, or at the player's feet when full) when vanilla Loyalty can't bring it:
  - out for more than 15 s, even stuck next to the player (`trident.max-flight-seconds`);
  - farther than 128 blocks (`trident.max-distance`);
  - another world, spectator, quit, server stop.
- **Death in flight:** it drops with the inventory (kept with keepInventory).
- **Portals:** a thrown trident does not go through them.
- **Attack Speed** also charges the throw faster.
- **Smite and Bane of Arthropods** count on thrown hits too (arrows keep "melee only").
- **Mastery:** a kill made while the trident is away counts on the flying trident.
- **Sneak + right-click without an Active Rune** still throws. On a chest or door (no skill there) it stays vanilla.
- **Loot:** a new, unused trident replaces the vanilla one (vanilla wear is not kept).
- **Old vanilla tridents** already owned by players stay as they are. A vanilla trident gets no Rune effect.
- **Creative:** a thrown trident is never given back (the item never left the inventory).
- **Look:** the item uses the vanilla model (`minecraft:trident`), nothing in the resource pack.
- **Wiki:** listed under Combat. It is not a Relic (not Legendary): the page says it replaces every trident. No sprite, as the pack has no trident texture.

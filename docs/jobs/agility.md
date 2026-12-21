# Agility — design (grilling session, 2026-11-29)

Work in progress. Terms are defined in `../../CONTEXT.md`. Every number lives in config and will be tuned by playtesting. Names are translated (English default + French).

**Agility** (FR: **Parcours**) — the Job for moving around the world.

**Not built yet** (2026-12-21, Alfred): only its card in the Codex Jobs page ("Not playable yet") and its planned wiki page exist.
_Avoid_: Parkour, Travel, Traversal

## Decided (Alfred, 2026-11-29)
- **Its own Job.** Agility = moving.
- **Scope** — these movements give Agility XP:
  - On foot: walking, sprinting, jumping, climbing (ladders, vines, scaffolding…).
  - In water: swimming and boats.
  - Elytra gliding, rockets included.
  - Mounts: horse, camel, strider… (taming and breeding stay with Ranching).
  - Minecarts never give XP (too easy to automate).
- **XP rule: distance + area.**
  - XP per block actually travelled.
  - Diminishing returns when the player keeps moving inside a small area (same idea as the mob-farm rule), so circles, ice-boat loops and elytra loops are pointless.
  - 0 XP when the player is not moving by themselves: pushed by water currents, bubble columns, pistons, slime launchers, knockback, or a vehicle/mount moving with no player input.
- **Balance between modes: same XP per minute.** XP per block is weighted per mode so every mode earns about the same XP per minute of travel: fast modes (elytra, ice boats, mounts) give less per block. Swimming and climbing get a little more per minute, since they are harder.
- **Gear: no tool.** Agility has a Rune Armor set and **Rune Elytras** (named elytras with Rarity, Trait, Rune slots and Capacity, like other Rune gear). A Rune Elytra takes the chest slot, so it replaces the chestplate, as in vanilla.
- **Vanilla elytras** stay usable with no Capacity and no Runes (like vanilla wooden tools). They are not Locked Gear.
- **Getting Rune Elytras:** their recipes can unlock before the End (low Agility levels are fine), but every Rune Elytra is made from an elytra, so in practice the player needs the End first.
- **Armor set mechanic: Momentum-like charge, "Élan"** (EN name to choose). Builds up while the player keeps moving without stopping; empties when they stop or take a hit. Each piece's Trait scales with it (like the removed Rhythm armor, D6; 1.1 armor goes by rarity lines instead, D7). Name must not clash with the existing Momentum Trait (axes/pickaxes).
- **Swiftness and Double Jump become Agility Runes** (they were general player Runes in `../player-runes.md`). They now come mostly from Agility Caches. Issue #296 must be adjusted.

## Open points
- English name of the armor charge.
- XP per block for each movement type, and the Account Rate.
- Size of the "small area" and how fast returns drop.
- Rune Elytra line (names, Traits, recipes, unlock levels).
- Mastery for Rune Elytras (blocks glided?).
- Other Agility Runes, Quest Types, Relics.

# Armor lines (1.1)

Shape of a line: `docs/rework-1.1.md` D7, D8. Built with the `ArmorLine` builder (`docs/architecture.md`).
Every piece is an **Upgrade** of the same piece one Rarity below (Runes carry over). No set bonus.
Numbers live in `config/traits.yml` (`traits.<line>_<piece>.<rarity>`).

## Storm (Damage, unlocked by Woodcutting)

**Built: Common, Uncommon, Rare (12 pieces).** Epic and Legendary come in later tickets.
Code: `content.items.StormArmorLineModule` + `StormListener`.

Effects (melee hits by the wearer only):
- **Might**: % more melee damage. Chestplate and leggings add up.
- **Strike**: % chance of lightning on the target. Each piece (helmet, boots) rolls its own chance.
  One strike = 4 HP (`traits.storm.lightning_damage`), lightning damage, no real bolt (no fire).
  Visual: `EffectUsedEvent` + preset `storm_strike`.

| Piece | Rarity | Trait | Numbers | Recipe |
|---|---|---|---|---|
| Helmet | Common / Uncommon / Rare | Strike | 4% / 7% / 10% | shape of vanilla armor |
| Chestplate | Common / Uncommon / Rare | Might | +6% / +10% / +15% | same |
| Leggings | Common / Uncommon / Rare | Might | +4% / +7% / +11% | same |
| Boots | Common / Uncommon / Rare | Strike | 3% / 5% / 8% | same |

Recipes (Job = Woodcutting):

| Rarity | Unlock | Materials (Mining + Woodcutting) | Made from |
|---|---|---|---|
| Common | Starter Recipe (Woodcutting 1) | Copper ingot (Mining) | the materials only |
| Uncommon | Woodcutting 4 (like the Copper Axe) | Dark oak log (Woodcutting) | the Common piece |
| Rare | Woodcutting 11 (like the Breeze Axe) | Diamond (Mining) | the Uncommon piece |

The Rare recipe (plain diamond) may change when D9 (rare Job materials for the top tiers) is decided.

Names: "Common Storm Helmet" / "Casque de tempête commun" (and so on). Protection follows `armor.*` by Rarity.

# Cursed: Colossus (#1092)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Hearts** are a max health layer (`AttributeLayers`, +2 HP per heart). They add up with Vitality.
- **Size** joins the Growth and Shrink sum (`AttributeRunes.addScaleBonus`), then the one clamp applies (-90% to +1500%). It is not a second layer: Growth 3 + Shrink 5 + Colossus 2 = +30% - 50% + 50%.
- **Move speed:** `AttributeLayers.cut`, applied last, multiplies (a +100% from Swiftness or others cannot erase it). Other curses multiply too.
- **Rank 1 / 2 / 3:** +5 / +10 / +15 hearts, +25 / +50 / +75% size, -15 / -30 / -45% speed. Numbers: `config/colossus.yml`.
- **Footsteps:** one every 2 blocks walked on the ground (not sneaking). Other players within 24 blocks hear an iron golem step, low and loud. The Colossus does not hear it. Look: `ColossusLook`.
- Textures: a placeholder until #1087.

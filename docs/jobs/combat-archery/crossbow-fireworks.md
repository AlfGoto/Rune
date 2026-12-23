# Crossbow fireworks

Decisions taken while building (issue #1020). The Combat & Archery design is in `../combat-archery.md`.

A **Rune crossbow** loaded with firework rockets follows its Runes, like with bolts.

## Rules

- **Damage:** vanilla rocket damage (stars and distance included) × (the crossbow's damage / 10). 10 is the Iron Crossbow's base damage (`tools.crossbow-damage-by-rarity`, first value). Rarity and the Damage Rune both count.
- **Wither and Fire Aspect:** every mob the explosion hits gets them.
- **Kills give Archery XP**, with Weapon Mastery, Quests and Caches.
- **The rocket remembers the crossbow** that shot it. Swapping items in flight changes nothing.
- A rocket with no star deals no damage (vanilla).

## Small decisions

- **The shooter's own blast stays vanilla.** Their Runes never hurt them more. Everyone else takes the scaled damage, players too (like bolts).
- **Offhand crossbow:** no Damage Rune bonus to the damage, like bolts. Its Rarity counts.
- **Wither reads the crossbow**, not the item in hand. (A bolt's Wither still reads the main hand when it lands.)

## No change

- Vanilla crossbow, gliding rockets (Elytra, Dash), rockets placed by hand.
- Laser Rune: the beam still replaces the shot.
- Allay Marksman and Arrow Rain still shoot bolts. The Turret shoots rockets: `turret-fireworks.md`.
- Siege Crossbow: a rocket explodes on the first mob (no pierce).

# Veinstrike (FR: Frappe en veine)

Alfred, 2026-12-24. A Mining x Combat Rune: **Veinminer, for mobs.** Your hit runs through a pack.

- **Legendary, passive, sword-like** (sword, dagger, axe, trident), **Max Rank 3**. Job: Combat.
- A hit also hits the **mobs of the same type linked to the target**: each one within 3 blocks of the one before.
- **Rank = the most mobs hit, the first included: 4 / 8 / 16.**
- **Full damage to each.** Each linked hit is a normal hit of the weapon: Smite, Wither and Fire Aspect work, kills count for the weapon.

## Small decisions

- **Only a full-strength hit starts it** (attack bar full), so spam clicking does nothing.
- **A linked hit never starts another Veinstrike.** Sweep hits don't start one.
- Weapon copies (Turret, Allay Squire, Blade Orbit) carry it, like every effect.
- Hostile mobs only. Never players, pets or passive animals.
- Linked hits do not push the mobs, so the pack stays together.
- One server-wide limit of linked hits per tick, so 8 orbiting swords never lag.

## Look: a vein of ore lighting up between the mobs

- **The link** = a crooked line, like a crack in stone, from chest to chest: gold dust turning to red (`DUST_COLOR_TRANSITION`). It stays about half a second.
- **The hit travels.** Bright gold sparks (`TRAIL`) race along the line to the next mob. The mob is hurt when they arrive.
- **One ring of mobs after the other**, 2 ticks apart, so you see it spread.
- **On each mob:** a burst of `CRIT` and `WAX_ON`, and an amethyst note, higher at each ring.
- At most 12 particles per link.

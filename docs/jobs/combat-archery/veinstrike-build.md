# Veinstrike: decisions taken while building

The design is in `veinstrike.md`. Numbers: `config/veinstrike.yml` (`runes.veinstrike`).

- **Full attack bar** = 90% or more (`full-swing`), like the "every hit counts" rule.
- **What starts it:** a swing of the player's own arm, a weapon copy hit, a thrown Rune trident, or a thrown Boomerang sword (see `sword-combos.md`). Damage a Rune deals by itself (Zap, Thorns, Storm) does not.
- **Linked** = 3 blocks or less between the two mobs (`link-range`). Same mob type, hostile only.
- **The vein is planned at the hit.** A mob that walks away during the few ticks of the spread is still hit.
- **Server limit:** 24 linked hits per tick (`max-hits-per-tick`). The next ones wait. One that waited 20 ticks too long is dropped (`max-wait-ticks`).
- The vein stops if the player dies, leaves or changes world.
- **Look:** 9 dust + 3 sparks per link; the burst on each mob is on top (6 `CRIT`, 4 `WAX_ON`).
- **French name:** Frappe en veine.

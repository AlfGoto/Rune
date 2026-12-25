# Cursed: Berserk (#1095)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Bonus:** max % of the Rank times `(max health - health) / (max health - 1 heart)`: 0 at full health, the maximum at the last heart. With Glass, max health is the cut one.
- **Damage:** through `PlayerDamage` (every weapon hit, once).
- **Food:** the `SATIATED` and `EATING` regain reasons are cancelled. Everything else (golden apple, potions, Vampire, Verdant, Allay Medic) heals, times `1 - cut%`: 0 / 25 / 50%.
- **The cut multiplies:** it is applied on the final amount (`HIGHEST`).
- **Look:** red dust and a heartbeat sound around the player. The beat goes from every 2.5 s at full health to every 0.4 s at the last heart (`BerserkLook`).
- Textures: placeholder until #1087.

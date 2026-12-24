# Damage % on the player

- **You need to:** add a damage % that is on the player (a Player Rune, a curse), for every weapon.
- **Use:** `ctx.get(PlayerDamage.class).add(player -> percent)` (`gameplay.weapons`, depend on `PlayerDamageModule`). It multiplies melee, shots, lasers and weapon copies, once per hit. Who made a weapon hit: `PlayerDamage.attacker(event)`.
- **Never:** `WeaponDamage.EFFECT_IDS` for a player effect (it only reads weapons), or your own damage listener.

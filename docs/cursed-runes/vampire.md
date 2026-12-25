# Cursed: Vampire (#1084)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- Fits sword-like and bow-like weapons. Max Rank 4. Numbers: `config/vampire.yml`.
- **Heal:** % of the final damage of every weapon hit (melee, shots, rockets, tridents, lasers, weapon copies, Veinstrike). At most 4 health (2 hearts) per hit. The weapon of the hit counts: a shot counts the weapon that shot it, a copy its own weapon.
- **Burn:** once a second, true damage (no Resistance, no Fire Protection, no armor). It can kill. Creative and Spectator are safe.
- **Daylight:** Overworld, day, no rain or storm, nothing above the player's eyes (`MOTION_BLOCKING_NO_LEAVES`: leaves do not shade).
- **The curse follows the hotbar** (and the offhand): the highest Rank burns, Ranks never add up.
- **Bats:** real bats, not saved (`setPersistent(false)`), removed on logout, death, stop and when the weapon leaves the hotbar. Marked `IgnoredMobs` and `RewardlessMobs`; no drops, no XP. A killed bat comes back 100 ticks later with a puff of smoke.
- **Hits go through them:** damage from the vampire (melee, own shots) to their own bats is cancelled. Others can still kill a bat.
- Looks: `VampireLook`. Eyes and mist are shown to others only, so the vampire's own view stays clear.
- Textures: a placeholder until the design ticket is done.

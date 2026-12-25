# Rune Bearers: the Reward (small decisions)

The design is in [`../rune-bearers.md`](../rune-bearers.md). Number: `config/bearer_reward.yml`.

- A hit is credited to the player in the damage event, or to the shooter of a projectile (Turret and Allay hits count as the player).
- Wither wounds count through the player damager (Withering sets the player as the damager).
- Fire wounds (`FIRE`, `FIRE_TICK`) have no damager: they count for the killer Paper has set (`getKiller`, set by Burning). Other causes (lava, falls) never get credit: the killer stays set after the fire ends.
- The 60 s window counts from the last hit of each player.
- **No helper in time = no Rune.** Nothing drops for `/kill`, lava or a fall.
- Only online players get a Rune. A Bearer that unloads, despawns or is removed forgets its helpers.
- The look is one preset per Rarity (`rune_bearer_reward_<rarity>`).

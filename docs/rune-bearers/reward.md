# Rune Bearers: the Reward (small decisions)

The design is in [`../rune-bearers.md`](../rune-bearers.md). Number: `config/bearer_reward.yml`.

- A hit is credited to the player in the damage event, or to the shooter of a projectile (Turret and Allay hits count as the player).
- Fire and Wither wounds have no damager: they count for the killer Paper has set (`getKiller`).
- The 60 s window counts from the last hit of each player.
- Only online players get a Rune. A Bearer that unloads forgets its helpers.
- The look is one preset per Rarity (`rune_bearer_reward_<rarity>`).

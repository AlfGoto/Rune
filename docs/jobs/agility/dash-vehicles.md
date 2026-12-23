# Dash in a boat and on a mount: small decisions (#962)

- Numbers: `config/dash_vehicles.yml` (under `runes.dash`).
- **Only the player who steers.** Same rule as the movement XP: first rider, a saddle (harness for a Happy Ghast), the stick for a pig or a strider. A passenger cannot dash.
- Same cooldown as the Dash on foot and gliding. No dash while sneaking.
- **A Dash adds to the speed the vehicle already has** in that direction.
- **Boat, Space:** 5 small pushes over half a second, the way the boat looks. Rank 1 adds 0.8 blocks per tick, +20% per Rank. Several sources add up, as when gliding.
- **Mount, double-tap:** one push that way (seen from the rider's look), with a small hop. Rank 1 adds 1.2 blocks per tick. Each further block of Dash adds what it adds on foot.
- Every mount that can be steered works (also pig, donkey, mule, nautilus, Happy Ghast).
- Space on a mount stays the mount's jump. A double tap in a boat does nothing.
- Look: a splash and a gust behind a boat, a dust kick under a mount.

# The boat or mount a player steers

- **You need to:** know if a player steers a boat or a mount (to move a Rune to it, or push it), with the same rule as movement XP.
- **Use:** `Mounts` (`gameplay.agility`, static): `steeredBy(player)` = the mount (empty on foot, as a passenger or in a boat); `vehicleOf(player)` = the boat or mount, or null.
- **Never:** `player.getVehicle()` with your own saddle, stick or passenger checks.

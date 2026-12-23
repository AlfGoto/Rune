# The mount a player steers

- **You need to:** know if a player steers a mount (to move a Rune to it, or push it), with the same rule as mount XP.
- **Use:** `Mounts.steeredBy(player)` (`gameplay.agility`, static): the mount, empty on foot, as a passenger or in a boat.
- **Never:** `player.getVehicle()` with your own saddle, stick or passenger checks.

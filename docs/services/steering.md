# Steered vehicle

- **You need to:** know which boat or mount a player steers (a passenger does not).
- **Use:** `SteeredVehicle.of(player)` (`gameplay.agility`): the vehicle, or null. Same rule as the movement XP (first rider, saddle or harness, the stick for a pig or a strider).
- **Never:** your own `getPassengers()` / saddle check.

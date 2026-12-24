# Heartbeat

- **You need to:** run something every N ticks for each player.
- **Use:** `Heartbeat.every(ticks, phase, (player, effects) -> …)`. Use `phase` to spread work (Zap: 0/5/10/15). Once for the whole server, not per player (mobs, the world): `Heartbeat.server(ticks, () -> …)`.
- **Never:** `runTaskTimer`.

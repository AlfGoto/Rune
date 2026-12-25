# Blade Orbit on a Rune Bearer

Small decisions (tunable in `config/blade_orbit_bearer.yml`):

- **Who:** any zombie (husk, drowned...). If it holds no sword, it gets an iron sword (never dropped).
- **Neutral mobs:** a zombified piglin only has swords while angry at a player (`angry-only`, like Zap). The swords go when the anger ends.
- **Swords:** 1 + Rank = 2 / 3 / 4.
- **Damage:** 3 per sword hit on a player (own number, not the player's Rune), one hit per 0.5 s per sword (that interval is `blade_orbit.hit-interval-seconds` in `runes.yml`, shared with the player Rune).
- **Only players** (Survival, Adventure) are hurt. Never mobs, Allays or pets.
- **The orbit is `BladeOrbits`** (`updateAgainstPlayers`), one key per Bearer. `BearerAbility.onRemoved` removes the swords on death, despawn, unload and transform.

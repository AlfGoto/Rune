# Cursed: Necromancer (#1096)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **One shared check:** an ally is tagged `RisenMobs.markAlly`, which also calls `IgnoredMobs.mark`. Every picker that skips ignored mobs (Zap, Turret, Blade Orbit, Homing, Allay, Veinstrike...) skips allies with no change. A new picker must use `IgnoredMobs.isIgnored`.
- **Hits and area Runes:** any damage whose cause is a player is cancelled on an ally (melee, arrows, crashes). An ally's damage on a player, a tamed pet, an Allay or another ally is cancelled, and it never targets them.
- **Pets:** a tamed pet's hit on an ally is cancelled too, like a player's.
- **Crumble:** soul smoke when the time runs out and when an ally dies. Logout and stop are silent.
- **Raise:** only a kill with a weapon (`KillWeapon`) raises. A kill by a risen mob never does (no chain). Same mob type, spawned where it died.
- **Limit:** a traitor does not count in the limit or the malus.
- **Malus:** -10% per ally, one `PlayerDamage` source (it multiplies with the other sources).
- **Time:** counted in beats (every 10 ticks) of the owner. Logout, stop and chunk load remove the risen mobs (the tag is on the entity, so a crash leaves none).
- **Their kills count as yours:** the mob they hit gets the owner as killer (vanilla). They give no Job XP, Cache or loot (`RewardlessMobs`).
- **No blue glow:** vanilla glow is white (team colour), so it cannot be blue. The soul flames and the thread of souls already mark the allies.
- **Creepers never rise:** an allied Creeper's blast would break blocks (player damage is cancelled, blocks are not).
- Textures: the placeholder Necromancer logo, until #1087.

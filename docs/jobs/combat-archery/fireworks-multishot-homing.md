# Multishot and Homing on firework rockets

Decisions taken while building (issue #1023). Rocket damage and kills: `crossbow-fireworks.md`.

## Rules

- **Multishot:** +1 rocket per Rank, same cone as bolts (`multishot-cone.md`). Each extra rocket is a copy: same stars, same flight duration, same crossbow and damage. No extra ammo.
- **Homing:** rockets steer like bolts, on different mobs when there are enough. A rocket still explodes on the mob it hits.
- Both work together.

## Small decisions

- **Every rocket of one shot counts.** A living entity hit by several of them takes each hit, even at the same moment (like Multishot's lasers). So Multishot multiplies the damage on one target.
- **Not the shooter.** Vanilla no-damage time still protects them: their Runes never hurt them more.
- **Bolts and arrows too:** `every-hit-counts.md`.
- Homing turns rockets as fast as arrows (`runes.homing.turn-degrees-per-tick`). Rockets are slower, so they curve tighter.
- Only a Rune crossbow's rockets home. Never a gliding (boost) rocket or one placed by hand.

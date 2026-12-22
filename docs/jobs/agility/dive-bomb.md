# Dive Bomb: small decisions (#972)

- Numbers: `config/dive_bomb.yml`. It has **no Job yet**, like Ground Slam.
- **Speed needed: 1.4 blocks per tick** (28 blocks/s) when landing. A firework rocket flies at about 1.7. A steep dive reaches it too.
- The speed is the total speed (down and forward): a fast, low landing explodes too.
- Only the first touch after the air is a landing. Sliding along the ground never explodes again.
- Any wings count (vanilla elytra, Elytra Rune, Icarus): it only checks that the player is gliding.
- The explosion is like the Ground Slam impact: mob armor reduces it, and the held weapon adds nothing.
- That landing gives no fall damage and no crash damage. Hitting a wall in the air is not a landing: it hurts as usual.
- Landing in water or lava: nothing.
- Look: a big blast, a ring of smoke and sparks at the radius, two explosion sounds. No fire.

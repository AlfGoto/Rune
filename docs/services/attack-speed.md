# Attack Speed

- **You need to:** make a weapon act faster (hits, draw, reload, own clock).
- **Use:** `AttackSpeed` (`gameplay.weapons`): base = full-power actions per second (`ToolStats.attackSpeed`), the `attack_speed` effect is a % that multiplies it (`AttackSpeed.multiplier(percent)`, `perSecond(base, percent)`). A sword-like item carries it as its vanilla attribute; the `Heartbeat` beat only speeds up the draw and reload of a main-hand bow or crossbow. A feature on its own clock reads `WeaponStats.attackSpeed()`.
- **Never:** Your own attack-speed attribute, your own draw-timer code.

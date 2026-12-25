# Overdrive: decisions taken while building

- **Speed:** `SpeedBonuses.registerByValue`: value = +100 / +200 / +300 %. Returns 0 when the food bar is empty.
- **Price:** each block costs exhaustion `0.5 x (value / 100)` (x1 / x2 / x3). Vanilla: 4 exhaustion = 1 food point, so x1 is 8 blocks per food point.
- **Area effect:** a block broken with `BreakCause.EFFECT` costs a quarter (`area-share`). Allay breaks and bare hands cost nothing. Creative and Spectator cost nothing.
- **Empty bar:** the bonus stops at once (a `FoodLevelChangeEvent` refreshes the speed of the block being mined).
- **Curses:** Overdrive has no % malus of its own. Other curses use `SpeedBonuses.CURSE`: applied last, they multiply.
- **Config:** `config/overdrive.yml`.
- **Look:** the smoke and sparks come from the player hand (the tool), not the broken block.

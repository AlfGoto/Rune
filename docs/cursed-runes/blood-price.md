# Cursed: Blood Price (#1083)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Hook:** `ClickPrice` in `Activations` (`priceWith`). It covers every effect that has a cooldown: tool Runes, Dash (its 4 s minimum goes away too) and every Relic. All of it lives in `Activations` and `BloodPrice`.
- **"Has a cooldown":** `cooldownSeconds > 0`, or marked `cooldownAtEnd` (Turret, Flying Sword, Worm Form, Rune and Relic: their cooldown starts at the end). With Blood Price, `activations.ended(...)` starts no cooldown.
- **No cooldown = free:** Charged Jump, Ground Slam, Take-off and Boomerang cost nothing and work with 3 hearts or less and inside the 0.5 s gap.
- **One input = 3 hearts** (`hearts` in `config/blood_price.yml`), paid once after the loop, only if a paid effect really started. A Rune and a Relic on one input pay once. Echo's second fire is not an input: free.
- **Turning off an effect that still runs** is free, even with 3 hearts or less or inside the gap.
- **Never kills:** health must be above 3 hearts or no paid effect fires. Health is set directly, so armor does not help.
- **0.5 s** (`gap-seconds`) between two paid inputs, counted from the last paid one. Kept with `CooldownService` (key `blood_price`, floor = the gap, so Recharge never shortens it).
- Max Rank 1 (`valueIsRank(1)`). Texture: `blood_price.json` already exists.
- **No `EffectLook` (decided):** the only look is the vanilla hurt animation. No particle, no sound. A class would be empty, so none is added. Add one later if Alfred wants a custom look.
- **Bow, crossbow, trident, rod:** still sneak + right-click, as for every Active Rune.

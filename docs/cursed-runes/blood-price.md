# Cursed: Blood Price (#1083)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Hook:** `ClickPrice` in `ActiveRunes` (`priceWith`). With Blood Price the Runes of a click skip the cooldown check and the cooldown start. Own-button movement Runes (Dash...) never go through `ActiveRunes`, so they are not touched.
- **One click = 3 hearts** (`hearts` in `config/blood_price.yml`), paid once after the loop, only if a Rune really fired. Echo's second fire is not a click: free.
- **Turning off a Rune that still runs** does nothing new: free.
- **Never kills:** health must be above 3 hearts or nothing fires. Health is set directly, so armor does not help.
- **0.5 s** (`gap-seconds`) between two paid clicks, counted from the last paid click.
- Max Rank 1. Texture: `blood_price.json` already exists.
- **No `EffectLook` (decided):** the only look is the vanilla hurt animation. No particle, no sound. A class would be empty, so none is added. Add one later if Alfred wants a custom look.
- **Gap:** kept with `CooldownService` (key `blood_price`, floor = the gap, so Recharge never shortens it). The Rune is registered with `valueIsRank(1)`. Service doc: `docs/services/click-price.md`.
- **Bow, crossbow, trident, rod:** still sneak + right-click, as for every Active Rune.

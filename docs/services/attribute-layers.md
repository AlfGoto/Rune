# Attribute layers

- **You need to:** change speed, scale, step height... for a while.
- **Use:** `AttributeLayers.set / clear(owner, attribute, effectId)` (layers compose). Highest value counts instead of adding up (Auto-step's step height): `raiseTo(owner, attribute, effectId, value)`, again on each `Heartbeat` beat. The price of a curse (% taken away, applied last, never under a floor): `cut(owner, attribute, effectId, percent, floor)`, again on each beat. A player's whole bonus on an attribute, from every source: `AttributeLayers.bonus(owner, attribute, ignoredKey)` (slowdowns never count).
- **Never:** `new AttributeModifier` in a feature, a list of speed Runes and Traits.

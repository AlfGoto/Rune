# Effect looks

- **You need to:** play particles or a sound when an effect fires.
- **Use:** `EffectUsedEvent.fire(player, effectId, center, blocks, radius)`; the look is a preset in `visuals/feedback/EffectPresets`.
- **Never:** `spawnParticle` / `playSound` in gameplay or content.

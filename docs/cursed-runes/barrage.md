# Cursed: Barrage (#1090)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- The Rune is its own effect (`barrage`, +2 / +4 / +6). A live source (`ActiveEffects.addLive`) adds it to `multishot`, so it is the same effect as Multishot everywhere (bows, crossbows, wands, copies).
- The price is an `AttackSpeed.CURSE` source: -35 / -55 / -70% (`price-1..3` in `config/barrage.yml`). Applied last, it multiplies.
- Fits `BOW_LIKE` (bow, crossbow, wand).
- Texture: a placeholder until design ticket #1087.

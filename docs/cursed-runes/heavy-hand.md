# Cursed: Heavy Hand (#1091)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Numbers:** damage +60 / +120 / +180%, Attack Speed -15 / -30 / -45% (`config/heavy_hand.yml`).
- **Damage** is a real damage % (`WeaponDamage.EFFECT_IDS`): it multiplies with Damage Runes and shows in the weapon tooltip.
- **The price** is an `AttackSpeed.CURSE` source (live), a fixed share of the damage (`price-ratio: 0.25`, so 15 / 30 / 45): applied last, multiplies, several curses multiply.
- **Weapon copies** (Turret, Blade Orbit...) read the same sources, so they hit hard and slow too.
- Look: a low iron thud and a puff of dirt dust on the mob (`HeavyHandLook`).
- Textures: the Heavy Hand placeholders of the Cursed textures (design ticket #1087).

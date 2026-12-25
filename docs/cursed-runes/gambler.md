# Cursed: Gambler (#1094)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **The roll:** first the miss (20 / 30 / 40%): factor 0. Else an even draw from x0 to the maximum (x3 / x4 / x5).
- **Order:** it runs last: after every damage % (NORMAL) and after Warden's Fang's extra (HIGHEST, its module is enabled first). So it multiplies the result, and a miss is really 0 (the price can't be erased).
- **One roll per damage event:** a melee hit, an arrow, a weapon copy hit. Veinstrike's linked hits are copy hits, so they roll their own.
- **Which weapon:** the copy that hits (`WeaponCopies.hittingCopy`), the copy or weapon that shot the projectile (`WeaponCopies.copyOfArrow`, `ShotWeapon`), else the held main hand.
- **Not for what hurts by itself:** same rule as Glass (`PlayerDamage.attacker`).
- **Jackpot:** a luck of 0.9 or more (config `jackpot-luck`) gets the gold burst.
- Look: `GamblerLook`, die sounds (low and flat to high and bright by luck). Textures: already in the pack.

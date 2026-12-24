# Weapon damage %

- **You need to:** add a damage % (also against one mob type).
- **Use:** `WeaponDamage.apply(base, sources)` (`gameplay.weapons`): every damage % source multiplies (+100% and +100% on 10 = 40). A new damage % effect adds its id to `WeaponDamage.EFFECT_IDS`; one that only counts against a mob type (Smite, Bane of Arthropods) goes in `WeaponDamage.AGAINST` and gets its type check in `WeaponDamageListener.typesOf`. Main hand only (a bow shot from the offhand gets no %). Melee: the item already carries the %, `WeaponDamageListener` only adds the `AGAINST` ones (`WeaponDamage.applyAgainst`, only `ENTITY_ATTACK`: sweep hits stay vanilla); a shot's arrow carries the % of the main-hand weapon that shot it (`BowShotListener`). A weapon copy that shoots uses `WeaponCopy.hitDamage()`, then `ShotWeapon.remember`.
- **Never:** Adding damage % with `Stacking.total`, your own `setDamage` factor.

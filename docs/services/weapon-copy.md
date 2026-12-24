# Weapon copy

- **You need to:** hit or shoot with a weapon in place of the player, with all its effects.
- **Use:** `WeaponCopies` (`gameplay.weapons`). Used by Turret, Allay Squire, Allay Marksman, Blade Orbit, Arrow Rain.
- **Never:** your own damage maths, `target.damage` in a feature, re-reading the player's main hand.

## Take the copy
- `copyOf(player, tool)`, or `copyOf(tool, sources)` for a hotbar weapon: a `WeaponCopy` snapshot (weapon, base damage, base Attack Speed, **all** effect sources).
- `copy.hitDamage()` = damage with every damage %. `copy.perSecond()` = with the Attack Speed Rune.
- `WeaponCopy.advance(charge, perSecond)` = the copy's own attack clock (call it each tick).

## Hit
- `hit(copy, owner, target)`: damages **as the owner** (Wither, Smite and kill XP see it), never multiplied twice.
- `hitNoKnockback`: the same, pushes nothing (Turret).
- `strike(copy, owner, target)`: a hit with no arrow or beam (arrow damage type, always lands, no knockback, only what `mayHurt` allows: Arrow Rain's missed mobs).

## Shoot
- `shoot(copy, owner, muzzle, target, shots, speed)`: one arrow (damage remembered, no pickup, no knockback). `shoot(..., aim, ...)` takes a direction instead of a mob.
- `beam(copy, owner, muzzle, laser, effectId, range, yawOffset)`: a laser from `muzzle`. `beamNoKnockback`: pushes nothing.
- `shootRockets(copy, owner, muzzle, targets, rocket, shots, speed)`: a crossbow copy, one firework rocket per mob (no item used; same damage, Wither, Fire Aspect and XP as an arrow; fires no `CopyShotEvent`).
- Each arrow or beam fires a `CopyShotEvent` (a copy fires no bow event): a weapon Trait that acts on a shot listens to it.
- Homing: `HomingListener.track(owner, arrows, copy.sources())`. Multishot's different mobs: `TurretModule.pickDifferent`.

## Who gets hurt, who gets the credit
- Targets: `ZapTargets`. A shot only hurts what `copy.mayHurt(target)` allows: hostile mobs, or every mob for `copy.againstAllMobs()` (Arrow Rain). Arrows: `CopyArrowListener`.
- `copyOfArrow(arrow)` gives the arrow's copy back (Wither and kill XP use it).
- A listener that reads the owner's effects on a hit must use `WeaponCopies.hittingCopy()` when it is not null, never the held item.

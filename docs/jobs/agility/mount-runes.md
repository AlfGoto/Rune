# Agility: Runes on a mount (#973)

The rule is in `../agility.md`, "On a mount, the player's Runes take effect on the mount". Small decisions taken while building:

- **A mount** = what gives mount XP (`Mounts`, same rule as `Ride`): a saddled horse, donkey, mule, camel, nautilus..., a harnessed Happy Ghast, a saddled pig or strider with its stick in hand. A boat is not a mount. A passenger's Runes stay on the passenger.
- The values are the Rune's own, by Rank, the same as on foot.

| Rune | On the mount |
|---|---|
| Swiftness | Faster (movement speed, and flying speed for a Happy Ghast) |
| Moon Jump | Lower gravity |
| Auto-step | Step height; the highest one counts. A ridden mount already steps 1 block or more, so Rank 1 changes nothing |
| Soul Speed | No slowdown while the mount stands on soul sand or soul soil |
| Frost Walker | Freezes the water around the mount while it is on the ground |
| Feather Falling | Cuts the mount's fall damage, and no longer the rider's |

- Feather Falling moves to the mount, so a rider who falls with the mount takes full damage (other Protections still apply to the rider).
- No particles or sound of its own on a mount.
- The mount goes back to normal when the player gets off, stops steering (stick put away), dies or quits, and when the server stops. Its attribute layers are transient: they are never saved.

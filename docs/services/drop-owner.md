# Ground item owner

- **You need to:** drop an item on the ground that comes from a player's break or kill, so Magnet can pull it (and only that player's Magnet).
- **Use:** `DropOwner.drop(player, location, stack)` instead of `dropItemNaturally`.
- **Vanilla code that spawns items** (`breakNaturally`): wrap it in `DropOwner.claim(player, () -> ...)`.
- **Read:** `DropOwner.isOwnedBy(item, player)`. `MagnetListener.sweep` pulls only owned items.
- **Never:** pull "every item nearby": death drops and a friend's drops would be stolen.
- Allay Collector does not use this: its behaviour is wanted.

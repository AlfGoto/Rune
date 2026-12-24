# Replanter

- **You need to:** replant with a seed or sapling from the inventory.
- **Use:** `Replanter.plant(player, block, data, item)` (`gameplay.planting`): none in the inventory = no plant, Creative pays nothing, not a `placed` block. Used by tree and crop Replant; the Allay's Harvester and Forester reuse it.
- **Never:** Your own `removeItem` + `setBlockData`.

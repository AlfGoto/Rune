# Rune Bearers (FR: Porteurs de Rune)

Asked by Alfred, 2026-12-24. **A rare hostile mob that uses a real Rune against you. Kill it: it drops that Rune.**
Every number is a small decision, in `config/rune_bearers.yml` (the Reward window: `config/bearer_reward.yml`), tuned by playtests.

## Rules

- **Far from spawn only.** A mob can be a Rune Bearer from a minimum Danger Level (`danger.md`): Overworld 30, Nether 60, End 30.
  - Overworld 30 = about 2,000 blocks by day, 1,000 by night. Nether 60 = about 500 blocks.
- **Rare:** 1% of natural hostile spawns at the minimum, +0.1% per Danger Level above it, never more than 4%.
- **Natural spawns only.** Never a spawner, a spawn egg or a command: no farm. Never a boss.
- **At most one within 64 blocks.**
- It replaces nothing and adds no spawn: a normal mob becomes a Bearer when it spawns.
- **Its Rune's Rank follows the danger, not the player:** Rank 1 at the minimum, Rank 2 at +15 Danger Level, Rank 3 at +30.
- **x2 health** on top of the Danger Level boost, and a bit bigger (x1.25). A baby stays small.
- It stays a Bearer when its chunk unloads. It despawns like any mob.

## You must see it coming

- It **glows** in the Rarity colour of its Rune.
- Its **Rune floats above its head**, turning slowly.
- Its name shows the Rune and the Rank: "Zombie · Blade Orbit II".
- A low sound the first time it targets a player.

## First Runes

| Rune | Who can carry it | What it does to you |
|---|---|---|
| Zap | any hostile mob that walks | Zaps the nearest player within 5 blocks, every 2 s |
| Blade Orbit | zombie family, holding a sword | Swords turn around it and cut players who come close. Rank 1 / 2 / 3 = 2 / 3 / 4 swords |
| Multishot | skeleton family, with a bow | Shoots 1 extra arrow per Rank, in a round cone |

- **Its effects only hurt players**, never other mobs, Allays or pets.
- Its damage has its own config numbers: the player's Rune numbers are for hitting mobs.
- A new Rune for Bearers = its own class and its own module. No list to edit.

## Reward

- **It drops its Rune, at its Rank, only if a player helped.** Nobody hurt it in the last 60 s (`/kill`, lava, a fall) = no Rune.
- **Everyone who helped gets their own copy:** each player who hurt it in the last 60 s (their Turret, Allay, Wither or fire counts).
- The Rune goes straight into the inventory, or at the player's feet when it is full.
- A sound and particles in the Rarity colour, like a good Cache.
- The rest is a normal kill: loot, Job XP and Caches do not change.

# Rune Bearers: the base and Zap (small decisions)

The design is in [`../rune-bearers.md`](../rune-bearers.md). Numbers: `config/rune_bearers.yml` and `config/zap_bearer.yml`.

## Who

- Never a Bearer: bosses, the Warden, the Elder Guardian, prop mobs.
- A table mob that replaces a natural spawn (`danger.md`) counts as natural.
- A Bearer that turns into another mob (zombie to drowned) stays a Bearer if that mob can carry the Rune.
- "64 blocks" counts the loaded Bearers.

## Zap

- Damage: 2 per Rank (Rank I = 1 heart), before armor.
- It needs to see the player. Players in Creative or Spectator are never picked.
- Not carried by mobs that do not walk: Ghast, Phantom, Vex, Blaze, Guardian, Shulker.
- Neutral mobs (Enderman, Zombified Piglin) only zap while angry at a player.

## Look

- The floating Rune rides on the mob and turns one eighth every half second.
- The glow colour comes from a team on the main scoreboard, one per Rarity (`rb_<rarity>`, a short name on purpose).
- The test command spawns a husk for Zap: it does not burn by day.

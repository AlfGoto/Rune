# General Player Runes (2026-11-29, Alfred, #296)

General Player Runes (the Runes in this table; Aegis also has its own section below). The four Protections used to be here: since D16 they are **Armor Runes**, see the last section. Fit: `PLAYER`. Numbers live in `config.yml` under `runes.<id>` (`base`, `per-rank`, `max-rank`) and are tuned later by playtests. Value at Rank N = base + per-rank x (N - 1).

| Id | Effect | Rarity | Base / per Rank | Max Rank |
|---|---|---|---|---|
| `vitality` | Extra max health (`Attribute.MAX_HEALTH` modifier, own key) | Rare | +2 HP (1 heart) / +2 HP | 5 |
| `aegis` | Absorption hearts that refill (`Attribute.MAX_ABSORPTION` modifier, own key) | Rare | +2 HP (1 heart) / +2 HP, one heart every 10 s / -1 s (min 4 s) | 7 |
| `swiftness` | Faster movement (`Attribute.MOVEMENT_SPEED`, `MULTIPLY_SCALAR_1`, own key) | Uncommon | 5% / +5% | 5 (25%) |
| `double_jump` | Extra jumps in the air | Epic | 1 jump / +1 jump | none |
| `recharge` | Shorter cooldown of every Active Rune on every tool and every click Trait (D5; effect `cooldown_reduction`, read by `CooldownService` from the player) | Common | 8% / +8%, total clamped to 60% | 5 (40%) |
| `growth` | Bigger player (`Attribute.SCALE`, see "Growth and Shrink") | Common | +10% / +10% | 150 (x16) |
| `shrink` | Smaller player (`Attribute.SCALE`) | Common | -10% / -10% | 9 (-90%) |

Except Swiftness and Double Jump (Agility Runes, see "Agility"), they have no Job, so Rune Caches can give them with the other general passive Runes. They use their own Rune id as model (textures: `tools/texture-gen/v3/runes.py`). Names and descriptions: `lang/<language>/player_runes.json`.

## Ender Pocket (D28, #656)

- `ender_pocket`, Rare, Fit `PLAYER`, **+1 ender chest row per Rank**, Max Rank 3 (3 + 3 = 6 rows, the limit of a plain chest view). Numbers: `runes.ender_pocket` (`base` 1, `per-rank` 1, `max-rank` 3).
- Opening an ender chest with the Rune shows a **plain chest view** (no Drawn menu) of 3 + N rows. Code: `gameplay.playerrunes.EnderPocket`.
- The first 27 slots are the **real vanilla ender chest** (copied in, written back on every click and on close). The extra rows are in `PlayerStorage` under `ender_pocket/items`, as Base64 of the item bytes (`storage.ItemStackCodec`).
- A lower Rank only hides rows: their items stay stored and come back with the Rank. **Not built:** the removal guard (refuse removing the Rune while rows hold items, D28). See `docs/design-decisions.md`, "Later".
- No texture yet (default model).

## Life Sight (D29, #658)

- `life_sight`, Uncommon, Fit `PLAYER`. **Rank = range:** 8 / 16 / 24 / 32 blocks, Max Rank 4. Numbers: `runes.life_sight` (`base` 8, `per-rank` 8, `max-rank` 4).
- A health line `❤ 14` (red heart, white number, rounded up) above **hostile mobs (`Enemy`) and other players**. No animals, villagers, the wearer, or Spectators.
- **Only the wearer sees it:** `PrivateDisplays.showTextOn` (text display riding the target, billboard, lifted 0.35 blocks). Code: `gameplay.playerrunes.LifeSight`.
- `Heartbeat` every 4 ticks: adds lines in range, updates changed text, removes lines out of range or whose target died.
- Lines go away on quit, on Rune removal (range 0), and on plugin stop.
- Texture: an eye with a red pupil (`tools/texture-gen/v3/runes.py`).

## Protections: Armor Runes (D16, built)

Not Player Runes anymore: they **never fit `PLAYER`**. Code: `content.runes.ArmorProtectionRunesModule`.

| Rune | Fits | Rarity |
|---|---|---|
| `protection` (all damage) | every armor piece | Common |
| `fire_protection`, `blast_protection`, `projectile_protection` | every armor piece | Uncommon |
| `feather_falling` | boots only (like vanilla) | Rare |

- Numbers (`runes.<id>` in config): Fire, Blast, Projectile Protection = 10% / +10% per Rank, Max Rank 3. `protection` is weaker: 5% / +5% per Rank, Max Rank 3. Feather Falling = 8% / +8% per Rank, Max Rank 5.
- Causes (`EntityDamageEvent.DamageCause`): fire = FIRE, FIRE_TICK, LAVA, HOT_FLOOR; blast = BLOCK_EXPLOSION, ENTITY_EXPLOSION; projectile = PROJECTILE; fall = FALL.
- `ProtectionListener` reads `ActiveEffects.total` (worn pieces, Broken pieces give nothing). The damage is multiplied by `1 - reduction`. Pieces stack, and the total of a type is **clamped to 80% in code** (`Protections.MAX_PERCENT`).
- `protection` reduces every cause except VOID, KILL, SUICIDE, STARVATION, WORLD_BORDER, CUSTOM (like vanilla, those ignore armor). **It adds to the typed Protection of the cause, then the one 80% cap applies** (e.g. Protection 20% + Fire Protection 30% = 50% fire).
- Not in this version: Poison/Wither, Freeze, Drowning, Magic.

## Vitality and Swiftness

- Transient attribute modifiers with their own keys (`rune:vitality`, `rune:swiftness`), so Swiftness does not fight the held-tool move speed (HeldTraits, Canopy Stride).
- Set again 10 times a second, on join and on respawn. Removing the Rune (or the armor piece) removes the modifier. Lowering max health clamps current health. Raising it does not heal.
- **Swiftness also makes gliding faster, by the same %** (rockets and the gliding Dash too), like every speed bonus: `jobs/agility/faster-gliding.md`.

## Growth and Shrink (2026-12-05, Alfred, #457)

Two cosmetic Player Runes that change the player's size. Common. Fit: `PLAYER`.

- One shared transient modifier on `Attribute.SCALE`, key `rune:scale`, `MULTIPLY_SCALAR_1`.
- Value = Growth total - Shrink total (`Stacking.total` of each). Growth 3 + Shrink 5 = -20%.
- **Clamped in code**: never below -90% (scale 0.1), never above +1500% (scale 16, the vanilla max of `SCALE`).
- Growth has no design cap ("it would be funny"). Max Rank 150 is only the technical cap where it reaches x16.
- In `config.yml` Shrink is a positive number (`base: 10`, `per-rank: 10`); the code subtracts it.
- **Always on**, no toggle.
- **Only the size changes**: reach, step height, speed and jump do not follow.
- Same refresh as Vitality / Swiftness (10 times a second, join, respawn). Removing the Rune removes the modifier.
- They use the `test_rune` model until a texture exists.
- Capacity: a Rune costs 1 + (Rank - 1) for Common, and Player Capacity is 40 at most. So **Growth tops out at Rank 40 (x5)** in practice; x16 needs more Capacity (decided: Capacity rules apply to every Rune).

Open (playtests decide, not built):

- Shrink gives a tiny hitbox (PvP, mobs, small gaps). No limit for now.
- A player who grows inside a cave can get stuck in blocks (maybe suffocate).
- Not in this version: a toggle, combat rules, reach / step height scaling.

## Aegis (2026-11-29, Alfred, #312)

Named Aegis (FR: Égide) so it does not clash with the vanilla shield (`Fit.SHIELD`).

| Rank | Max hearts | Refill delay |
|---|---|---|
| 1 | 1 | 10 s |
| 2 | 2 | 9 s |
| 3 | 3 | 8 s |
| 4 | 4 | 7 s |
| 5 | 5 | 6 s |
| 6 | 6 | 5 s |
| 7 | 7 | 4 s |

- Config `runes.aegis`: `base` 2 / `per-rank` 2 (HP), `max-rank` 7, `delay-base` 10, `delay-per-rank` -1, `delay-min` 4 (seconds).
- Raises `Attribute.MAX_ABSORPTION` with its own modifier (`rune:aegis`), so the hearts can exist.
- Every delay, +1 heart (2 HP), up to the Rune's max. The timer runs whether or not the player takes damage. It starts when the Rune is installed, on join and on respawn.
- It only tops up to its own max. Absorption above it (golden apple) is left alone and never lowered.
- Uninstalling removes the modifier and the absorption above what other sources still allow.
- Checked 10 times a second, like Vitality. Code: `gameplay.playerrunes.AegisRune`.
- Description: max hearts and delay, from the same config (`{hearts}`, `{delay}`).
- MockBukkit has no `MAX_ABSORPTION` attribute: tests cover the refill and the absorption, the modifier is checked in game.

## Double Jump

- **Rank N = N extra jumps, no Max Rank.** Capacity is the only limit.
- Count of jumps = stacked value of the effect (`Stacking.total`) over the player and the armor they wear. Player + boots will add their jumps when Double Jump comes to boots.
- **Each new press of jump in the air is one jump** (`PlayerInputEvent`; a held key is one press). Survival / Adventure only. The player is pushed up and `fallDistance` is reset to 0.
- Flight (`allowFlight`) is never turned on: it needed a double tap for each extra jump, and it cancelled fall damage.
- No jump used in water, on a ladder, in a vehicle or while gliding.
- With wings (elytra): they open only when no jump is left.
- The "flying is not enabled" kick is cancelled only for 1 second (20 ticks) after the last jump, so nobody can float forever.
- Push: vertical speed `runes.double_jump.upward` (0.5; a normal jump is 0.42), plus `runes.double_jump.horizontal-boost` (0.15 = 15%) of the current horizontal speed.
- **A press that starts on the ground is a normal jump.** The key must be released before an air jump counts.
- Landing gives the jumps back, **only with a solid block under the feet** (server check). "On ground" comes from the client, so a hacked client cannot refill in the air. A short delay (6 ticks) after a jump stops the client's late "on ground" from refilling them.
- Feel of a wind charge: `Particle.GUST` and the wind charge burst sound under the feet.
- Creative and Spectator are never touched, nor players who can fly for another reason (`allowFlight` on: the Flying Sword Rune, another plugin).

## Fits and armor

The Runes fit `PLAYER` only (Alfred, #296). A `PLAYER` Rune never goes in armor, for every Rune: armor only takes Runes whose Fits name that piece. Rune Armor refuses them with the usual "does not fit" message. No new flag. Armor that already holds a Player Rune (installed before this rule) keeps it and it still counts; only new installs are refused. Double Jump on boots comes later as its own decision, with Armor Runes made for one piece (boots: Double Jump, fall damage; helmet: night vision, water breathing).

## Agility

Swiftness, Double Jump, Feather Falling and **Dash** (Common, no Max Rank, on foot and while gliding) are **Agility Runes**: they have the Agility Job, so only Agility Caches give them (#959). All Agility Runes are designed in `jobs/agility.md`, which also gives Double Jump its Ranks (+1 jump per Rank, no Max Rank; built, #969).

## Not in this version

- Armor Runes and Double Jump on boots.
- Other damage types (Poison/Wither, Freeze, Drowning, Magic).

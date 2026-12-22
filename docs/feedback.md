# Feedback

Visuals show what Gameplay does. Gameplay never depends on Visuals (ADR 0003).

## XP feedback (2026-11-13)
- `visuals.feedback` listens to `JobProgress.addJobXp` through a `JobXpListener`.
- Every gain shows `+12 Mining XP` in the action bar, with the Job icon in front (2026-11-28, see "Job icons" in `docs/art-direction.md`).
  - **Except passive XP (Alfred, 2026-12-22):** Agility gains show **no action bar line**. Moving gives them all the time, so the line spams and hides the useful ones.
  - All movement modes, and every other source of Agility XP (rewards, `/rune xp add`).
  - Decided: it is a property of the Job (`Job.builder(id).passiveXp()`), not a Job name check in `XpFeedback`.
  - The Job Level-up title and sound, and the Account Level-up message, are unchanged.
- A Job Level-up shows a title (the subtitle starts with the Job icon) and plays the level-up sound.
- An Account Level-up sends a chat message.
- All text is in `lang/*/feedback.json` (English + French).
- Admin `/rune xp set` and `/rune level set` show nothing.

## Unlock pop-ups (2026-11-14)
- When a Job Level unlocks something, the vanilla advancement pop-up shows it in the top-right corner (one per new node of the Unlock Tree).
- No chat announcement for these nodes.
- See "Unlock Tree" in `docs/design-decisions.md`.

## Rune visual feedback (2026-12-13)
- Active Runes with an area or dash effect fire `EffectUsedEvent`; `visuals/feedback/EffectPresets` has one preset per effect id. A new effect is an `EffectLook` class instead (ADR 0004), described in its Javadoc.
- Boomerang has its own feedback (trident throw and pickup sounds, no event). See the code.
- **One burst per use, never one particle per block.**
- Presets:
  - `great_dig`, `great_fell`, `bloom`, `allay_miner`, `harvest_wave`, `harvest_moon`: see the code.
  - `blast_mine` (1.1): explosion puff, stone cloud and debris at the mined block (20 particles), explode + stone-break sounds. Fired once per blast.
  - `great_blast` (1.1): same, bigger (45 particles, lower pitch).
  - `dash` (the Dash Player Rune): a breeze jump sound, a puff of white smoke at the feet and small gusts at the waist.
  - `ore_dash`, `dig_dash`, `tree_dash` (1.1): all three play a wind-burst sound and a cloud at the player feet. Fired by `Dash.dash` (the shared push): a new dash gets feedback by passing its id. Each adds its own touch:
    - Ore Dash: amethyst chime and crit sparks.
    - Dig Dash: gravel sound and a cloud.
    - Tree Dash: attack sweep sound and green sparkles (happy villager).
  - `veinminer`, `treefeller`, `tunnel`, `sweep` (also the Scythe, which has Sweep built in), `cascade`, `leaf_fall` (1.1): fired once per use, before the blocks change (per vein, tree, tunnel, sweep, cascade column, felled log). Skipped when nothing is affected, or when the player sneaks (Tunnel, Sweep).
    - Veinminer: amethyst chime, stone sound, crit sparks; electric sparks on up to 12 blocks of the vein.
    - Treefeller: wood crack and sweep sound, slash and green sparkles; sparkles on up to 12 blocks.
    - Tunnel: gravel sound, cloud and debris of the dug block.
    - Sweep: sweep and crop sounds, slashes and green sparkles over the square.
    - Cascade: bamboo sound, puff at the broken block, sparkles on up to 6 blocks of the column.
    - Leaf Fall: leaf-break sound, leaf debris around the log.
  - **Gear Trait feedback (1.1)**: `sandworm`, `rift`, `tunneler`, `starbreaker`, `tidecarver`, `timberfall`, `gourd_vein`, `ore_pull`, `warden_sonar`. Each Trait fires one `EffectUsedEvent` per use, before the blocks change (skipped when nothing is affected; Tunneler, Starbreaker, Tidecarver, Timberfall and Gourd Vein also skip when the player sneaks). Ore Pull fires only when ores are pulled.
    - Sandworm, Rift, Tunneler, Starbreaker: gravel and explosion sounds, cloud and debris at the first block, crit sparks on up to 12 blocks along the tunnel. Rift and Starbreaker (the big ones) are lower and bigger.
    - Tidecarver: splash and gravel sounds, bubbles and debris, a ring of splash at the sphere edge.
    - Timberfall: deep wood crack and block-break sound, sweep, green sparkles on up to 16 blocks.
    - Gourd Vein: wood and sweep sounds, melon debris, sparkles on up to 10 fruits.
    - Ore Pull (Worldheart): enderman and amethyst resonance sounds, portal swirl at the player, electric sparks on up to 12 pulled ores.
    - Warden sonar (new sound): sonic charge and sculk click, sculk souls and one ring of sculk pops around the player (ring radius capped at 8 blocks). Fired once per ping that finds ores.

## Stronger weak effects and the ready cue (D41-18, 1.1)
- **Ready cue:** `CooldownService.sweep(player)` runs 4 times a second from `Heartbeat` (registered in `HeartbeatModule`) and fires one `CooldownReadyEvent` per ended cooldown. `CooldownFeedback` plays a short chime and shows "<Rune> ready" (green, action bar). **Decided: only cooldowns of 3 s or more give the cue** (the short ones would only be noise). A cooldown restarted before the sweep gives no event.
- **Bigger presets:** `bloom` (green burst, ring, sparkles on crops; ring radius capped at 10), `harvest_wave`, `harvest_moon` / Eden (wide slash ring and green ring; ring radius capped at 12).
- **`ore_bloom` (new preset):** chime, then a green + glint burst on each new ore. **Decided: one `EffectUsedEvent` per mined block**, with every new ore in `blocks` (never one event per ore).
- Bloom's event now carries the crops and the radius.

# Prompt: Farming textures + pull request

Copy everything below the line into the agent (or into an issue with "@claude do this").

---

**Task: make all the Farming textures, then open the pull request.**

## 1. Read first (in this order)
1. `CLAUDE.md` (rules, PR rules, "How to test").
2. `CONTEXT.md` (glossary: use its terms, never its _Avoid_ words).
3. `docs/adr/` (5 short files; ADR 0004 = self-registering modules).
4. `docs/art-direction.md` and `docs/feedback.md` (and the Textures rule in `docs/design-decisions.md`, "Items").
5. `docs/jobs/farming.md`: the section **Textures needed** is your list. Read the rest only for names and Rarity.
6. `tools/texture-gen/README.md`, then the v3 scripts you touch.

## 2. Rules
- **Never draw PNGs by hand.** Add lines to `tools/texture-gen/v3/` and re-export.
- Strict **16×16**, vanilla 26.x look, 1 px dark outline, 3–4 shade ramps, fanciness ladder by Rarity.
- Build only what `docs/jobs/farming.md` lists. No extra items, Runes or menus.
- Do not edit shared files beyond the generator tables (ADR 0004).
- Small choices (exact colours, pixel details): decide, build, write them in `docs/art-direction.md` if they set a rule.
- If something contradicts `docs/`: say it in a PR comment, do not do it.

## 3. What to produce
- **New palettes** in `palettes.py`: hay/wheat gold, carrot orange, potato tan, beetroot red, pumpkin orange, melon green + red, berry red, glow-berry yellow, cocoa brown, cane green, cactus green, bamboo green, kelp dark green, nether wart red, mushroom red/brown.
- **25 Rune tool files** (hoes, Gourd Cleaver, Relics, Eden) in `tools.py`, as listed in `farming.md`. The Copper Hoe has 4 oxidation stages + 4 waxed copies.
- **`everflow_bucket.png`** (generated item).
- **20 armor icons + 10 worn layers** in `armor.py` (`rune:farming_<rarity>`, humanoid + leggings), wired through the `equippable` asset.
- **Rune logos and sockets** in `runes.py`: Sweep, Bloom, Harvest Wave; Specialist sockets (wheat, carrot, potato, beetroot, pumpkin, melon, nether wart, sugar cane, cactus, bamboo, cocoa, berries); Affinity socket for Mushroom Fields. Max Ranks: Sweep IV, Bloom III, Harvest Wave III.
- **Job icon** (8×8 mini iron hoe): `JOB_SHAPES` in `icons.py` and `Glyphs.JOBS`.
- **Menu icons**: `menu_locked_farming`, Unlock Tree Farming line icon.
- **Blueprint inks**: add `horn_of_plenty`, `crown_of_plenty`, `mantle_of_the_harvest`, `meadow_stride`, `furrow_step` to `BLUEPRINTS` in `blueprints.py`, then `export_all.py blueprints`.
- **Item definitions** in `src/main/resources/pack/assets/rune/items/<id>.json` and every new file listed in `files.txt`.

Run it with `pip install pillow`, `npm install minecraft-assets` in `tools/texture-gen`, then `MC_ASSETS=... python3 tools/texture-gen/export_all.py`.

## 4. Look at your work
Open every new PNG (scale it up). Check: readable at 16×16, matches its Rarity, matches the look in `farming.md`, no pixel outside the outline. Fix, re-export, look again.

## 5. Work in small steps
Ask yourself if one PR is too big. **Split into separate PRs per step** (Alfred's rule), for example:
1. Palettes + Rune tools (25 files)
2. Everflow Bucket + Job icon + menu icons
3. Armor icons + worn layers
4. Rune logos/sockets + Blueprint inks

One PR at a time. Never stack them without saying so.

## 6. Pull request (follow `CLAUDE.md` exactly)
- Run `./gradlew test` before pushing. **Never wait for CI.** Push once, at the end, to the PR branch (never `main`).
- Open it as a **draft**: `gh pr create --draft` (base `main`, `--assignee AlfGoto`).
- PR body: write `pr-body.md` at the repo root with the Write tool, use `.github/pull_request_template.md`, include `Fixes #<issue>`, then `gh pr create --body-file pr-body.md`. Never commit `pr-body.md`.
- **"How to test" comes first** (the only part Alfred reads):
  - follow the "How to test" rules in `CLAUDE.md` (no server steps, one command per line, Runes given then installed from the Loadout menu, the action not the setup);
  - every command written in full, ready to copy, each followed by **→ the exact message or result to expect**;
  - take real item ids and messages from the code and the `en_us` lang files, never guess;
  - before each step, check it works on this branch (item id exists, Rune fits the tool, Capacity fits);
  - a step per kind of texture: `/give` one of each Rune tool and look at it in hand and in inventory; the 4 copper stages and waxed; the Everflow Bucket; each armor set worn (all 5 Rarities); the Rune logos on a Rune item; the Job icon in the Farming XP action bar; the Blueprint inks;
  - never list `./gradlew test`;
  - what cannot be tested in game goes under **Can't test in game**, with the reason.
- Everything else goes in the collapsed Details block.
- Comment the PR link on the issue. Do not merge.
- If a BIG question is open, add one **Needs your answer** line above Details with your recommended answer.

## 7. End your reply with
A short summary (answer first, simple English, short lines) and a **Next step for you** line.

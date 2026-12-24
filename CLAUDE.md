# Rune: rules for Claude

Rune is a Paper plugin (Java 25, Gradle, base package `com.alfgoto.rune`) that adds an RPG layer to Minecraft.
Alfred (the owner) has ADHD: **answer first, then details. Simple English, short sentences, lists, one idea per line, bold the key point. No walls of text, no filler.**

## What to read (do not read everything)

**`@claude fix conflicts` (or any pure merge of `main`): read no docs.** Merge `main`, fix the conflicts, push. **Do not run `./gradlew`** (no test, no build): it is slow, and CI runs the build and tests on the push. If the conflict is on something the "No shared files" rules below forbid (a "Built" line, `pack/files.txt`), do not keep both sides: move the PR's text to its own file, as those rules say.

Otherwise, always read, in this order:
1. **The words:** `grep -n '_Avoid_' CONTEXT.md` (words never to use), then `grep -n '^\*\*<Term>\*\*' CONTEXT.md` for the terms of your task only. Never read the whole file.
2. **Before writing code:** `docs/architecture.md` (short), then the list of services: `cd docs/services && grep 'You need to' *.md`. Open the ones that match. **Use those services, never write your own copy.**

Never read `docs/history/` (archive, including the finished 1.1 rework and audit) unless a doc points you to a D-number or F-number there.

Then read **only what the task touches** (use `grep -n '^## ' <file>` to find the section, then read that section):

| Task touches | Read |
|---|---|
| Mining, Woodcutting, Farming or Excavation content | `docs/jobs/<job>.md` (Woodcutting details: `docs/jobs/woodcutting/`) |
| Combat or Archery content (weapons, weapon Runes, kill XP) | `docs/jobs/combat-archery.md`: "Files" table, then only the file it names |
| Fishing content (Fishing Spots, rods, fish, loot) | `docs/jobs/fishing.md`, and the feature's file in `docs/jobs/fishing/` |
| Agility content (movement XP, movement Runes, Icarus) | `docs/jobs/agility.md`, and the Rune's file in `docs/jobs/agility/` |
| Runes, Rank up, Max Rank, Capacity | `docs/design-decisions.md`: "Runes", "Capacity" |
| Effects, Stacking, Fortune / Smelt / Silk Touch | `docs/design-decisions.md`: "Stacking and drop effects" |
| Active Runes, right-click, sneaking | `docs/design-decisions.md`: "Active Runes and sneaking" |
| Codex, Loadout menus | `docs/design-decisions.md`: "Codex and Loadout menus"; `docs/art-direction.md`: "Menus" |
| Rune Tools, Rune Armor, Loadouts, Mastery, Traits | `docs/design-decisions.md`: "Tools & armor", "Items and Loadouts", "Rune Tool and Rune Armor stats", "Traits" |
| Rune or Trait texts in tooltips | `docs/design-decisions.md`: "Rune descriptions and tooltip wrapping", "Trait descriptions" |
| Crafting, Components, Blueprints, Upgrades, structure loot | `docs/design-decisions.md`: "Crafting" |
| Quests | `docs/design-decisions.md`: "Quests" |
| Caches, loot tables | `docs/design-decisions.md`: "Rune Caches"; `docs/rewards.md` |
| Job XP, anti-exploit, Block Tracking | `docs/design-decisions.md`: "Jobs", "Anti-exploit", "Platform & workflow" |
| Player Runes | `docs/player-runes.md` |
| Armor Lines (Bulwark, Gale, Storm, Verdant) | `docs/armor-lines.md` |
| Allay and Allay Runes | `docs/allay.md`: "Rules", "The Allay action", then the Rune's section |
| Danger Level, mob strength | `docs/danger.md` |
| Textures, items shown to players | `docs/design-decisions.md`: "Textures"; the matching sections of `docs/art-direction.md` |
| Particles, sounds, XP feedback | `docs/feedback.md` |
| Unlock Tree | `docs/design-decisions.md`: "Unlock Tree" |
| Places | `docs/design-decisions.md`: "Places"; the Paper API: `docs/research/places.md` |
| Wiki (`wiki/`) | `docs/adr/0005-generated-wiki.md`, `docs/wiki-design.md` |
| Custom blocks | `docs/adr/0006-custom-blocks.md` |
| Resource pack | `docs/research/resource-pack.md` |
| Changing the architecture itself | `docs/adr/` (0001 to 0004) |

Real textures exist: check `src/main/resources/pack/assets/rune/items/` and use them. Never draw PNGs by hand (`tools/texture-gen/`).

## Scope: small decisions vs BIG questions

Build only what `docs/` decided or what Alfred asked for in the issue. Never add a Rune, gear piece, Quest Type, command, menu, dependency or example code on your own.

- **SMALL = you decide, never ask:** balancing numbers, config values, recipe grids, names and French translations, lore and Trait texts, visuals, sounds, timings, implementation details. Pick a sensible value, build it, write it in `docs/` as decided (it can be tuned later).
- **BIG = ask Alfred in a comment, do not build:** a new feature or system not in `docs/` or the issue; a change to a rule already decided in `docs/`; anything hard to undo (stored player data, save format).
- **Removed in 1.1, do not add back on your own:** biome tools (the LANDS lines too), Affinity / Sanctuary / Specialist Runes, Job armor sets and their charges.
- If a change contradicts `docs/`, say so in a comment instead of doing it.
- Update `docs/` or `CONTEXT.md` when you change a decision or a term.

## Code rules

- **Reuse first:** a break loop, drop change, cooldown, timer, area scan, attribute change, per-player display, Find roll or new Rune always goes through its service in `docs/services/`. If none fits, say what was missing in the PR. When you add a service, create `docs/services/<service>.md`.
- Balancing numbers go in `src/main/resources/config/<module>.yml` (merged into one `config.yml` at build). Player-facing text goes in language files (English + French), never hardcoded.
- **No shared files.** Many PRs run in parallel: adding a feature never edits a file that other features edit too (ADR 0004). So:
  - **Never write what is built** ("Built:", "Status:", "not built yet", "(built)") in `docs/`. The GitHub issues say it.
  - **Decisions taken while building** go in a new file `docs/jobs/<job>/<feature>.md`, not in the Job's doc.
  - **A new Rune** has its own `config/<rune>.yml` (under `runes:`) and its own `lang/<language>/<rune>.json`, not `runes.yml`, `rune_descriptions.json` or another shared file.
  - **New particles or sounds**: a new `EffectLook` class (`visuals.feedback`), not a line in `EffectPresets`. Describe it in its Javadoc, not in `docs/feedback.md`.
  - **A new texture**: just add the file. `pack/files.txt` is built by Gradle.
- Run `./gradlew test` before pushing (except for `@claude fix conflicts` or a pure merge of `main`: no `./gradlew`). **Never wait for CI** (no `gh pr checks --watch`, no sleep loops: the runner is billed while it waits). Push once, at the end.

## Pull requests

- Push to the PR branch, **never to main**.
- From an issue: after pushing, open the PR yourself as a **draft**: `gh pr create --draft` (base `main`, head = your branch, `--assignee AlfGoto`). Draft means "Alfred, don't look yet": the review workflow marks it ready when he should.
- Never mark a PR ready yourself, except a PR that only changes `docs/`, `CONTEXT.md`, `README.md` or `CLAUDE.md` (no review runs on those): mark it ready with `gh pr ready` once pushed, and start its title with `5/5` (e.g. `5/5 Docs: ...`). Never add or change the `N/5` prefix on other PRs.
- On an existing PR, before you push: `gh pr ready --undo`. If you finish **without** pushing and the PR is a draft: `gh pr ready` (that starts a new review).
- PR body: write it to `pr-body.md` at the repo root with the Write tool, then `gh pr create --body-file pr-body.md` (never a multi-line `--body`, never a file in /tmp). Never commit `pr-body.md`. Use `.github/pull_request_template.md` and include `Fixes #<issue number>`.
- When you push to an existing PR, update its body too: `gh pr edit --body-file pr-body.md`.
- Then comment the PR link on the issue (never a "Create PR" link).
- Do not merge: Alfred merges.

### "How to test" (the only part Alfred reads)

It comes first. Everything else goes in the collapsed Details block.

- **Checkbox steps.** One step = one action, then **→ the exact message or result to expect**.
- **One command per step**, alone in its own code span, on one line, ready to copy.
- **Only test what the PR adds or changes.** What is already on `main` works: no step for crafting, Upgrades, installing a Rune, tooltips, French, cooldowns, texture animations, existing effect looks, unlock lists or config values, unless the PR changes that code.
- **Give the item directly** (`/rune give …`): no crafting, no materials.
- **Give Runes, then install them like a player:** `/rune give rune <id> <rank>`, then right-click the item in the inventory → click the Rune in the satchel (a Player Rune: Rune Codex → Runes → click it). Never `/rune debug install` or `install_player` (unless the PR changes them).
- **The action, not the setup:** "Mine an iron ore with the pickaxe", never `/setblock` first. No server steps (he knows `/preview`), and never say he is op or in Survival.
- **Check every step on this branch:** real ids, commands and messages (code and `en_us` files), the Rune fits the tool, Capacity and slots are enough, the Harvest Tier can mine the block.
- Never list `./gradlew test`.
- **Can't test in game:** what, why, and the test that covers it.
- A BIG question is open: one **Needs your answer** line above Details, with your recommended answer.

## Ending a reply

If Alfred must do something, end with a clear **Next step for you** line.

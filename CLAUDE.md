# Rune: rules for Claude

Rune is a Paper plugin (Java 25, Gradle, base package `com.alfgoto.rune`) that adds an RPG layer to Minecraft.
Alfred (the owner) has ADHD: **answer first, then details. Simple English, short sentences, lists, one idea per line, bold the key point. No walls of text, no filler.**

## What to read (do not read everything)

**`@claude fix conflicts` (or any pure merge of `main`): read no docs.** Merge `main`, fix the conflicts, push. **Do not run `./gradlew`** (no test, no build): it is slow, and CI runs the build and tests on the push. If the conflict is on something the "No shared files" rules below forbid (a "Built" line, a row in `docs/architecture.md`, `pack/files.txt`), do not keep both sides: move the PR's text to its own file, as those rules say.

Otherwise, always read, in this order:
1. `CONTEXT.md` (glossary): read its "_Avoid_" lines (`grep -n '_Avoid_' CONTEXT.md`), then only the sections for the terms your task uses. Use its terms, never its _Avoid_ words.
2. `docs/adr/0003-code-architecture.md` and `docs/adr/0004-self-registering-modules.md`. Dependency rule: **Content → Gameplay → Foundations, nothing depends on Visuals.** The other ADRs are in the table below.
3. **Before writing code:** `docs/architecture.md` (one table: what to use for each job) and `cat docs/services/*.md` (the newer ones). **Use those services, never write your own copy.**

Never read `docs/history/` (archive, including the finished 1.1 rework and audit) unless a doc points you to a D-number or F-number there.

Then read **only what the task touches** (use `grep -n '^## ' <file>` to find the section, then read that section):

| Task touches | Read |
|---|---|
| Mining or Woodcutting content | `docs/jobs/<job>.md` |
| Combat or Archery content (weapons, weapon Runes, kill XP) | `docs/jobs/combat-archery.md` |
| Fishing content (Fishing Spots, rods, fish, loot) | `docs/jobs/fishing.md` |
| Agility content (movement XP, movement Runes, Icarus) | `docs/jobs/agility.md`, and the Rune's file in `docs/jobs/agility/` |
| Runes, Effects, Stacking, Loadouts, Capacity | `docs/design-decisions.md`: "Runes", "Capacity", "Items" |
| Crafting, Components, Blueprints, Upgrades | `docs/design-decisions.md`: "Crafting", "Tools & armor" |
| Quests, Caches, loot | `docs/design-decisions.md`: "Quests", "Rune Caches"; `docs/rewards.md` |
| Job XP, anti-exploit, Block Tracking | `docs/design-decisions.md`: "Jobs", "Anti-exploit", "Platform & workflow" |
| Player Runes | `docs/player-runes.md` |
| Armor Lines (Bulwark, Gale, Storm, Verdant) | `docs/armor-lines.md` |
| Allay and Allay Runes | `docs/allay.md` |
| Danger Level, mob strength | `docs/danger.md` |
| Menus, textures, items shown to players | `docs/art-direction.md`; `docs/feedback.md` (and the Textures rule in "Items") |
| Unlock Tree | `docs/design-decisions.md`: "Unlock Tree" |
| Places | `docs/design-decisions.md`: "Places"; `docs/research/places.md` |
| Wiki (`wiki/`) | `docs/adr/0005-generated-wiki.md`, `docs/wiki-design.md` |
| Custom blocks | `docs/adr/0006-custom-blocks.md` |
| Core systems overview, why a Paper plugin | `docs/adr/0002-core-systems.md`, `docs/adr/0001-paper-plugin-not-mod.md` |
| Resource pack | `docs/research/resource-pack.md` |

Real textures exist: check `src/main/resources/pack/assets/rune/items/` and use them. Never draw PNGs by hand (`tools/texture-gen/`).

## Scope: small decisions vs BIG questions

Build only what `docs/` decided or what Alfred asked for in the issue. Never add a Rune, gear piece, Quest Type, command, menu, dependency or example code on your own.

- **SMALL = you decide, never ask:** balancing numbers, config values, recipe grids, names and French translations, lore and Trait texts, visuals, sounds, timings, implementation details. Pick a sensible value, build it, write it in `docs/` as decided (it can be tuned later).
- **BIG = ask Alfred in a comment, do not build:** a new feature or system not in `docs/` or the issue; a change to a rule already decided in `docs/`; anything hard to undo (stored player data, save format).
- If a change contradicts `docs/`, say so in a comment instead of doing it.
- Update `docs/` or `CONTEXT.md` when you change a decision or a term.

## Code rules

- **Reuse first:** a break loop, drop change, cooldown, timer, area scan, attribute change, per-player display, Find roll or new Rune always goes through the service in `docs/architecture.md`. If none fits, say what was missing in the PR. When you add a service, create `docs/services/<service>.md`.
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

- It comes first. Everything else goes in the collapsed Details block.
- Checkbox steps. Each step = one action, followed by **→ the exact message or result to expect**.
- **No server steps.** Alfred knows how to start `/preview` and join. He is op and in Survival: never say it.
- **One command per line**, alone in its own code span, on one line, ready to copy. Never chain commands, never put two in one step.
- **Runes: give them, then install them like a player.** `/rune give rune <id> <rank>`, then:
  - on a Rune Tool or Rune Armor: right-click the item in the inventory → click the Rune in the satchel;
  - on the player: open the Rune Codex → Runes → click the Rune in the satchel.
  - Never `/rune debug install` or `/rune debug install_player` (unless the PR changes those commands).
- **Say the action, not the setup.** "Mine an iron ore with the pickaxe", not "run `/setblock`… then mine it". Alfred sets up the world himself. Commands are only for what he can't get by playing (`/rune give …`, Job levels, Quests).
- Find real commands, item ids and messages in the code and the `en_us` lang files. Never guess.
- Before writing a step, check it works on this branch: the item id exists, the Rune fits the tool, its Capacity Cost fits the tool's Capacity and free slots, the Harvest Tier can mine the block.
- Never list `./gradlew test` as a step (CI runs it).
- **Don't test what is already on `main`.** Code already on `main` was tested and works. If the PR **uses** it without **changing** it, write no step for it (and don't spend time checking it): only test what the PR adds or changes. **Skip the steps to get there: give the item directly** with `/rune give …` (no crafting, no Upgrading, no farming materials), then test the new part. Examples:
  - **Crafting**: a recipe made with `CraftingRecipe` or `ArmorLine` crafts, locks by Job Level and shows in the recipe book. No "craft X" step: `/rune give` the result.
  - **Upgrades**: an `ArmorLine` Upgrade keeps the Runes.
  - **Texture animations** (`.png.mcmeta`) and an existing texture showing on its item.
  - **Rune install / uninstall**: satchel, sockets, Capacity and slot checks. Install the Rune, then test its effect only.
  - **Tooltips and lore** (`ItemRenderer`, `${value}` templates per Rank) and the **French** translation.
  - **Cooldowns** (`CooldownService`) and effect particles / sounds from an existing `EffectPresets` preset.
  - **Unlocks shown** in the Unlock Tree, Codex and wiki (`JobUnlocks`).
  - **Config values** being read.
  - If the PR **changes** any of this code, test that part as usual.
- What can't be tested in game goes under **Can't test in game**, with the reason and the test that covers it.
- If a BIG question is open, add one **Needs your answer** line above Details, with your recommended answer.

## Ending a reply

If Alfred must do something, end with a clear **Next step for you** line.

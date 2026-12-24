# Architecture: the rules to code by

The short version of ADR 0003 and ADR 0004. Read those only to change these rules.

## Layers

**Content → Gameplay → Foundations. Nothing depends on Visuals.**

| Package | Holds |
|---|---|
| `foundations` | config, storage, Block Tracking, triggers, areas, displays, modules |
| `gameplay` | the rules: Jobs, items, effects, Runes, weapons, Quests, crafting. Never imports `content` |
| `content` | what exists: Runes, gear, recipes, Quests, Finds (Java builders, numbers in config) |
| `visuals` | resource pack, lore, menus, particles. Reads anything, never changes a rule |

## A feature = a new module

- One class that implements `RuneModule`, tagged `@AutoService(RuneModule.class)`. It is found by itself: **never edit `RunePlugin`** or a list.
- In `enable(ctx)`: `ctx.listen(…)`, `ctx.provide(Type.class, object)`, `ctx.get(Type.class)`, `ctx.config()`, `ctx.subcommand(…)` (`/rune <name>`), `ctx.debug(…)` (`/rune debug <name>`).
- List every module whose service you `get` in `dependsOn()`.
- Read a registry when you use it, not in `enable`: content is added later.
- Its config is `config/<module>.yml`, its texts are `lang/<language>/<module>.json` (English + French). A key defined twice fails the build. Never repeat a default value in code.

## Services: never write your own copy

1. List them: `cd docs/services && grep 'You need to' *.md`.
2. Open the ones that match your task.
3. None fits: say what was missing in the PR.

## Always true

- **Placed blocks never multiply drops** and give no Finds: go through `BlockOrigin` (D39).
- **Area work has a budget**: never break or scan thousands of blocks in one tick (D43).
- **No task per player, per mob or per effect:** one shared loop (`Heartbeat`).

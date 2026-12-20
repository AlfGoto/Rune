## How to test
<!-- The only part Alfred reads. Rules: CLAUDE.md, "How to test".
     - No server steps: he knows /preview and how to join. He is op and in Survival: don't say it.
     - One command per line, alone, ready to copy. Then → what he should see.
     - Runes: /rune give rune <id> <rank>, then install them from the Loadout menu. Never /rune debug install.
     - The action, not the setup ("Mine an iron ore", not "/setblock ... then mine it").
     - Only test what the PR adds or changes. Code already on main that the PR uses unchanged needs no step (crafting, texture animations, Rune install, tooltips...). Give the item directly with /rune give.
     Check each step works on this branch (item exists, Rune fits, Capacity, slots, Harvest Tier). -->

**Get the gear**
- [ ] `/rune give <item id>`
- [ ] `/rune give rune <rune id> <rank>`
- [ ] Right-click the item in your inventory → click the Rune in the satchel → it sits in a socket

**Test**
- [ ] The action to do → what you should see

**Can't test in game**
<!-- What can't be tested, and why. Or remove this block. -->
-

<!-- Only if Alfred must decide something: -->
**Needs your answer:**

<details><summary>Details</summary>

## What
<!-- One line per change. -->
-

## Why
<!-- The problem this solves, or the decision it follows (link docs/ if useful). -->

## Docs updated?
- [ ] Yes, `docs/` or `CONTEXT.md` is updated
- [ ] Not needed (no decision or term changed)

</details>

Fixes #

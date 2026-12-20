# Wiki design (2026-11-29)

How the wiki (ADR 0005) looks. Validated by Alfred on the Design canvas "Rune Wiki — concept" (Home, Mining Job page, Rarities guide).

## Direction
- Sober and modern, like Linear or Vercel docs. **Not** "Minecraft kitsch": no pixel fonts, no stone textures as backgrounds, no chest-grid UI.
- The game shows through **its real sprites** (pixel art, `image-rendering: pixelated`) and **the Rarity colours**. Everything else is neutral.
- Follows the `unslop-ui` rules (github.com/yuwen-lu/unslop-ui). In short:
  - No icon or sprite inside a coloured rounded square. Sprites stand alone.
  - No badge pills ("New", "Playable"…), no glassmorphism, no gradients, no coloured shadows, no entrance animations.
  - No card inside a card. Prefer whitespace and 1px hairlines to boxes. At most one tinted panel per page.
  - Never `border-left` on a rounded box.
  - Hierarchy by size, weight and colour, not by containers.

## Tokens
Light and dark follow `prefers-color-scheme`. Use them as CSS variables (shadcn theme).

| Token | Light | Dark | Use |
|---|---|---|---|
| `--bg` | `#ffffff` | `#0b0b0d` | page |
| `--bg2` | `#f4f4f5` | `#17171a` | active nav item, selected filter, the one tinted panel |
| `--fg` | `#09090b` | `#f4f4f5` | text |
| `--muted` | `#52525b` | `#a1a1aa` | secondary text |
| `--line` | `#e4e4e7` | `#26262a` | hairlines, input border |
| `--accent` | `#4338ca` | `#a5b4fc` | links only |
| `--r-common` | `#52525b` | `#d4d4d8` | Rarity name colour |
| `--r-uncommon` | `#15803d` | `#4ade80` | |
| `--r-rare` | `#0e7490` | `#22d3ee` | |
| `--r-epic` | `#a21caf` | `#e879f9` | |
| `--r-legendary` | `#a16207` | `#fbbf24` | |

Text contrast must pass WCAG AA in both modes (the light Rarity colours are darker for that reason).

## Type
- Geist (400 / 500 / 600) for everything, Geist Mono for numbers in tables, commit hash, level numbers.
- Home title 44 px / 600 / −0.025em. Page title 36 px / 600. Section title 20 px / 600. Body 14–16 px. Small/secondary 12–13 px in `--muted`.

## Sprite sizes
16 px in the sidebar, 28 px in the Jobs list, 32 px in tables and upgrade lines, 40–48 px in feature spots. Always whole multiples of the source pixels.

## Layout
- **Sidebar** (232–260 px, hairline on the right): logo (Rune Codex sprite + "Rune Wiki"), then groups **Guide** (Overview, Rarities, Capacity & Ranks, Rune Caches), **Jobs** (playable Jobs with their icon, then "N more planned" in muted), **Browse** (All Runes, Rune Tools, Rune Armor, Quests). Active item: `--bg2`, `--fg`, weight 500.
- **Header** (56 px, hairline below): breadcrumb on the left; on the right `synced from main · <short sha>` in Geist Mono 12 px and a GitHub link, both muted.
- **Content**: max width 1040–1120 px, padding 56 px top, 40 px sides. On a phone the sidebar stacks above the content.

## Pages (as validated)
- **Home** (responsive, decided 2026-12-05): title 32 px on phones, 44 px from `sm` up. Jobs grid 1 / 2 / 4 columns. Rarities 2 / 3 / 5 columns (5 needs a desktop-wide window). Title + one-sentence intro + big search field (⌘K hint) + one line of counts ("25 Runes · 21 pickaxes · …"). A plain row of ~10 sprites. **Jobs**: 1 / 2 / 4 column grid, each Job = icon + name + one line; planned Jobs at 55% opacity, text "Planned". **How progression works**: 3 numbered columns with a hairline on top (Play a Job → Grow your Account → Install Runes). **Rarities**: 5 columns, each = Rune stone + Cache sprites, gem + name in its colour, Tool Capacity; links to the Rarities guide.
- **Rune page** (`/runes/<id>`): sprite 48 px, name, Rarity (gem + colour), Passive/Active, Job links. Ranks table (Rank, Value, Effect, Capacity Cost, Cooldown for Active): Max Rank row in bold, or Ranks 1–10 plus a line when the Rune has no Max Rank. Then Fits, How to get it, Variants (sprite per ore / wood), Related (same Rarity, same Job).
- **Job page**: icon + title, description, one line of counts. Underlined tabs: Runes, Pickaxes (or the Job's tool), Armor, Quests, XP per block. **Runes tab**: Rarity filter (plain buttons, the selected one on `--bg2`, each with its gem; "All" first; count on the right) and a table with hairline rows: Rune (sprite 32 + name + "Active" in muted when it is one), Rarity (in its colour), Max Rank (mono), Per Rank, Fits. **Decided (2026-12-05):** the Runes tab lists the Runes that fit the Job's tool (Mining = pickaxe, Woodcutting = axe, Farming = hoe, Excavation = shovel), because the export has no Job on a Rune. "Per Rank" = the Rank I description, else "+N per Rank". **Good to know** = the Job's XP rules, its best block and its Account Rate. Right column: **Level unlocks** (mono level + text) and **Good to know** (muted paragraphs). **Upgrade lines**: one row per line, a label then sprite + name + Rarity per step, separated by `→` (or `+` when pieces are combined).
- **Tool and Armor tabs (decided 2026-12-05):** one route per tab, like Quests and XP: `/jobs/<id>/<tool plural>` (e.g. `/jobs/mining/pickaxes`) and `/jobs/<id>/armor`. Tab order: Runes, the tool, Armor, Quests, XP per block. **Upgrade lines are built from the exported recipes** (`upgradesFrom`): a chain follows single-parent upgrades from a piece with no parent; a piece with 2+ parents is a fusion line (its parents joined by `+`, then `→` the result; a fusion always shows its full recipe, and a piece that feeds a fusion is shown only there, so chains stop before it); lone pieces are listed after the lines as "Standalone". Only the line **labels** (Unbreaking, Speed…) are a small hand-written map in `wiki/lib/upgrade-lines.ts`. Below the lines, a table of every tool (sprite, name, Rarity, unlock, Harvest Tier, Capacity, Trait). The Armor tab is a table of slots (rows) × Rarities (columns), each cell a sprite + name linking to `/gear/<id>`. Every piece links to its gear page.
- **Job tabs (decided 2026-12-05):** one route per tab: `/jobs/<id>`, `/jobs/<id>/<tool plural>`, `/jobs/<id>/armor`, `/jobs/<id>/quests`, `/jobs/<id>/xp`. Quests and XP tabs only show for a Job that has the data. **Quests tab**: eligibility, Tier level needs and Reroll Token rules in sentences, then a table (Quest Type × Tier, Tier names in their Rarity colour, mono sizes). **XP per block tab**: multiplier and 0 XP rules in sentences, the XP table sorted by XP, then the level curve (levels 5, 10, 15, 20, 25, 50, 100). **Level unlocks** (right column, every tab): mono level + unlocks from the export (no Caches: the export drops them, every Job gives them; one line under the list links to `/rune-caches`), plus the Quest Tiers that need a level ("Legendary Quests" at 25). `test_` ids are skipped. The tab list comes from one `jobTabs()` in `wiki/lib/data.ts` (Job shell and tab route both use it); the build check `wiki/scripts/check-job-tabs.mjs` (`postbuild`, so it runs on `npm run build` only, not on `deploy` or `preview`) fails when a Job tab link has no built page. **Never use `export const dynamicParams = false` in the wiki:** there is no incremental cache on the Worker (`open-next.config.ts`), so the prerendered page is not found and the route 404s (the `notFound()` guard in the page handles unknown tabs). The multiplier sentences are hand-written: deepslate ×1.25 and bone meal ×0.25 (config `jobs.bonemeal-multiplier`) must be updated by hand if those values change.
- **Rarities guide**: one row per Rarity separated by hairlines: gem + name in colour + one sentence; the Rune stone, Cache and an example tool with captions; a 2×2 list of facts (Tool Capacity, Harvest Tier, Armor ≈, Quests). Then one tinted panel with 3 short notes.

- **Guide pages (decided 2026-12-05):** `/rarities`, `/capacity-and-ranks`, `/rune-caches` (no `/guide` prefix). Short hand-written prose; every number is read from the JSON (`rarities.json`, `capacity.json`, `caches.json`). `capacity.json` holds Player Capacity, Rune Capacity Cost, tool Capacity and Mastery, and the Account XP curve. `rarities.json` also has `armorPoints` (protection of a full set, the "Armor ≈" fact).
- **Search (decided 2026-12-05):** Ctrl+K / ⌘K opens a search dialog on every page; the Home search field opens the same one. Client-side index at `/search-index.json`, loaded on first open. Groups in order: Runes, Tools, Armor, Components, Jobs, Guides. Max 6 results per group. Empty query shows Jobs and Guides (also max 6 per group). Each result has its sprite and Rarity colour. Built as a native `<dialog>` styled like shadcn Command (no `cmdk` yet: packages can't be installed by the agent).
- **Browse pages (decided 2026-12-05):** `/runes`, `/gear/tools`, `/gear/armor`, `/quests` (the sidebar Browse links point there).
  - One table per page, same look as the Job Runes table.
  - Filters: Rarity, Job, and Fits (Runes only). All kept in the URL (`?rarity=epic&job=woodcutting`).
  - A Rune's Job = its `jobs` + the Jobs whose tool it fits.
  - Quests: Quest Types by Job. The Rarity filter shows that Tier's target; "All" shows the five targets, each in its Rarity colour (hover = Tier name).

## Gear export

- Evolve is not exported until the first Evolution exists.
- Relic sources list every loot table, each with `via`: `chest` (structure loot) or `quest` (Legendary Quest of the Job, table `rune:quests/<job>`).

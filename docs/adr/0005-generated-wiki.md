# 0005 — A wiki generated from the plugin

**Status:** Accepted (2026-11-29)

## Context
Players need a reference for every Job, Rune, tool, armor piece, Quest and Rarity. Writing it by hand would go stale on every balance change. The code already holds everything in one place: content modules fill registries (ADR 0004), numbers live in `config.yml`, names and descriptions in `lang/<language>/<module>.json`, and textures in the resource pack.

## Decision
A wiki **generated from the plugin**. Nobody edits game data by hand. The look is in `docs/wiki-design.md`.

### 1. Where
- The site lives in this repo, in a `wiki/` folder. Export, sprites, site and data change together.

### 2. Export (Gradle task + PR workflow)
- `./gradlew exportWiki` enables every module through `ModuleLoader` in a test `RuneContext` (MockBukkit, like the tests), then writes JSON files under `wiki/data/`.
- **Never parse Java source as text**: read what the plugin actually loads.
- Numbers come from `config.yml` as loaded (base value, per Rank, ratio, Max Rank…), not from the docs.
- Text comes from the merged English lang files: names, and the **same description templates as the in-game tooltip** (`rune.item.<id>.desc`, Trait descriptions), filled with the values of each Rank. The wiki and the game always say the same thing.
- Everything is exported, Relics and Fused Relics included (no spoiler hiding).
- Jobs not built yet are listed as "planned" (same list as `JobsMenu.PLANNED`).
- Output is **split into small, sorted, stable files** (`wiki/data/jobs/mining.json`, `wiki/data/runes/veinminer.json`…): sorted keys, 2-space indent, final newline. Two PRs rarely conflict on it, and running the export twice gives the same bytes.
- **The JSON is committed, and CI keeps it fresh**: `.github/workflows/wiki-data.yml` runs on every push to a PR. It runs the export and, if the JSON changed, commits it to the PR branch. It also runs on push to `main` as a safety net (two PRs can each be fresh but stale together) and commits only if something changed. Commits made with the workflow token don't re-trigger workflows (no loop).

### 3. Sprites (Node script, at build time)
- `wiki/scripts/sprites.mjs` runs before `next build` and copies the pack PNGs (no image library) from `src/main/resources/pack/` into `wiki/public/sprites/` (git-ignored), keeping the pack's folder layout.
- The wiki stacks, crops and upscales them in CSS (`image-rendering: pixelated`), at whole multiples of the 16×16 source.
- Rune icons are composed like the pack: Rarity stone + logo + socket (variants) + Rank numeral (gold at Max Rank).
- Job icons: `font/jobs.png` (white 8×8 glyphs → used as a CSS mask so they take the text colour in light and dark mode). Planned Jobs use `item/menu_locked_<job>.png`.
- Rarity icons: `font/rarity.png`, 5 glyphs of 8×8. Caches, tools, armor, Components, Codex: their item PNG. Animated textures (`.mcmeta`, e.g. Legendary stone and Cache): first frame for now.

### 4. Site
- **Next.js with static export (`output: 'export'`) + Tailwind + shadcn/ui**, TypeScript. Effect UI was rejected: public preview, not on npm yet.
- English only for now, **no URL prefix**. Other languages will get a `/<locale>/` prefix (e.g. `/fr/...`); English stays unprefixed.
- Light and dark mode follow the browser's system setting.
- Pages: Home, one page per Job, one page per Rune (variants such as `Affinity: <place>` are listed on their Rune's page), one page per Rune Tool / Rune Armor piece / Component, guide pages (Rarities, Capacity & Ranks, Rune Caches), browse pages, ⌘K search (client-side).
- SEO: one static page per item, sitemap, meta and Open Graph per page.
- No analytics for now.

### 5. Hosting and deploy
- **Cloudflare Workers with static assets only** (no Worker script). Static asset requests are free and unlimited, storage is free → **$0** on the free plan. No env variables.
- **Deploy by Cloudflare's own Git integration (Workers Builds)**, set up by Alfred in the dashboard: production branch `main`, root directory `wiki`, build `npm run build`, deploy `npx wrangler deploy`. No GitHub secret, no deploy workflow.
- **Preview builds** are on: every PR gets a preview URL, posted as a comment by Cloudflare. That is how wiki PRs are tested.
- Cloudflare only builds the site from the committed JSON; the export (which runs the plugin, so needs Java) happens in GitHub Actions (§2).
- `wiki/wrangler.jsonc` sets `assets.directory` to the export folder and `not_found_handling` to the 404 page.
- Address: the free `*.workers.dev` subdomain first; a custom domain can come later.
- The header shows the short commit the wiki was built from.

## Consequences
- A balance change in `config.yml` reaches the wiki on the next push to `main`, with no doc to update.
- PRs that change content or config get the regenerated JSON committed automatically.
- Content modules must keep everything in registries + config + lang (already the rule): anything hard-coded elsewhere won't appear on the wiki.
- Guide prose (how progression works, what Rarity means) is the only hand-written part; its numbers are read from the exported JSON.

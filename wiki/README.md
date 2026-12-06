# Rune Wiki

Static site generated from the plugin's exported JSON (`wiki/data/`). See docs/adr/0005-generated-wiki.md, docs/wiki-design.md and docs/design-decisions.md.

Next.js (App Router, static export) + Tailwind + shadcn/ui + Geist.

## Run it locally

```
cd wiki
npm install
npm run dev      # http://localhost:3000
npm run build    # static site in wiki/out/
```

## Notes
- Pages never read files: they call `lib/data.ts`, the only reader of `wiki/data/**`. It reads `lib/data.generated.ts` (static imports of every data file), so nothing touches the file system on Cloudflare Workers. That file is git-ignored: `npm run build`, `npm run dev` and `npm run lint` regenerate it first. To regenerate it by hand: `node scripts/generate-data-index.mjs`.
- Theme: light/dark follow the system (`prefers-color-scheme`). Tokens are in `app/globals.css`.
- The short sha in the header: `WORKERS_CI_COMMIT_SHA` (Cloudflare), else `git rev-parse --short HEAD`, else `dev`.

// The one place that knows the wiki's public address (ADR 0005 §4).
// Change it here when a custom domain replaces the *.workers.dev address.
export const SITE_URL = "https://rune-wiki.alfgoto.workers.dev";

export const SITE_NAME = "Rune Wiki";

/** "Veinminer — Rune Wiki". Page titles are set through the layout template, this is for OG images. */
export const withSiteName = (title: string) => `${title} — ${SITE_NAME}`;

/** Absolute URL of a path such as "/runes/veinminer". */
export const absoluteUrl = (path: string) => `${SITE_URL}${path === "/" ? "" : path}`;

export const cap = (s: string) => s.charAt(0).toUpperCase() + s.slice(1);

/** Keeps a meta description short enough for a search result (about 160 characters). */
export function clip(text: string, max = 160): string {
  const t = text.replace(/\s+/g, " ").trim();
  return t.length <= max ? t : `${t.slice(0, max - 1).trimEnd()}…`;
}

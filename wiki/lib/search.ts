import { getComponents, getGear, getJobs, getRunes } from "./data";

// The search index, built at build time from the export (see app/search-index.json/route.ts).
// The browser loads it when the search opens. Nothing here runs in the browser.

export type SearchGroup = "Runes" | "Tools" | "Armor" | "Components" | "Jobs" | "Guides";

export type SearchEntry = {
  group: SearchGroup;
  /** Item or Rune id, used for the sprite. */
  id: string;
  name: string;
  href: string;
  rarity?: string;
  /** Base Rune id when the entry is a variant (shares its logo). */
  logo?: string;
  maxRank?: number | null;
  planned?: boolean;
  /** One short line shown under the name. */
  hint?: string;
  /** Lower-case text searched after the name (descriptions, Trait text, variant names). */
  text: string;
};

const GUIDES: { id: string; name: string; href: string; text: string }[] = [
  { id: "rarities", name: "Rarities", href: "/rarities", text: "common uncommon rare epic legendary cursed tier colour harvest tier capacity" },
  { id: "capacity-and-ranks", name: "Capacity & Ranks", href: "/capacity-and-ranks", text: "capacity cost rank mastery loadout slots account level" },
  { id: "rune-caches", name: "Rune Caches", href: "/rune-caches", text: "cache loot odds drop reward milestone" },
  { id: "cursed-runes", name: "Cursed Runes", href: "/cursed-runes", text: "cursed curse power price lock cache altar wither maudit" },
];

const clean = (s: string) => s.replace(/\s+/g, " ").trim().toLowerCase();

export function buildSearchIndex(): SearchEntry[] {
  const out: SearchEntry[] = [];

  for (const r of getRunes()) {
    out.push({
      group: "Runes",
      id: r.id,
      name: r.name,
      href: `/runes/${r.id}`,
      rarity: r.rarity,
      maxRank: r.maxRank ?? null,
      hint: r.ranks[0]?.description,
      text: clean([...r.ranks.map((k) => k.description ?? ""), ...(r.variants ?? []).map((v) => v.name)].join(" ")),
    });
    for (const v of r.variants ?? []) {
      out.push({
        group: "Runes",
        id: v.id,
        name: v.name,
        href: `/runes/${r.id}`,
        rarity: r.rarity,
        logo: r.id,
        maxRank: r.maxRank ?? null,
        hint: "Variant",
        text: clean(`${r.name} ${v.subject.replace(/_/g, " ")}`),
      });
    }
  }

  for (const g of getGear()) {
    out.push({
      group: g.kind === "tool" ? "Tools" : "Armor",
      id: g.id,
      name: g.name,
      href: `/gear/${g.id}`,
      rarity: g.rarity,
      hint: g.trait?.name,
      text: g.trait ? clean(`${g.trait.name} ${g.trait.description}`) : "",
    });
  }

  for (const c of getComponents()) {
    out.push({ group: "Components", id: c.id, name: c.name, href: `/components/${c.id}`, rarity: c.rarity, text: "" });
  }

  for (const j of getJobs()) {
    out.push({
      group: "Jobs",
      id: j.id,
      name: j.name,
      href: `/jobs/${j.id}`,
      planned: j.status === "planned",
      hint: j.status === "planned" ? "Planned" : undefined,
      text: clean(j.description ?? ""),
    });
  }

  for (const g of GUIDES) out.push({ group: "Guides", id: g.id, name: g.name, href: g.href, text: g.text });

  return out;
}

import type { Metadata } from "next";
import {
  getComponentById,
  getComponents,
  getGear,
  getGearById,
  getJob,
  getJobs,
  getRune,
  getRunes,
} from "./data";
import { absoluteUrl, cap, clip } from "./site";

const label = (s: string) => cap(s.replace(/_/g, " "));

/** Every page of the site, in one list: the sitemap and the checks read it. */
export const GUIDE_PAGES = [
  { path: "/rarities", title: "Rarities" },
  { path: "/capacity-and-ranks", title: "Capacity & Ranks" },
  { path: "/rune-caches", title: "Rune Caches" },
  { path: "/cursed-runes", title: "Cursed Runes" },
];

export function allPaths(): string[] {
  return [
    "/",
    ...getJobs().map((j) => `/jobs/${j.id}`),
    ...getRunes().map((r) => `/runes/${r.id}`),
    ...getGear().map((g) => `/gear/${g.id}`),
    ...getComponents().map((c) => `/components/${c.id}`),
    ...GUIDE_PAGES.map((g) => g.path),
  ];
}

/** Title (without the site name: the layout template adds " — Rune Wiki"), description, canonical. */
function meta(path: string, title: string, description: string): Metadata {
  const d = clip(description);
  return {
    title,
    description: d,
    alternates: { canonical: path },
    openGraph: { title, description: d, url: absoluteUrl(path), type: "website", siteName: "Rune Wiki" },
    twitter: { card: "summary_large_image", title, description: d },
  };
}

export function runeMeta(id: string): Metadata {
  const r = getRune(id);
  if (!r) return {};
  const jobs = r.jobs.map((j) => getJob(j)?.name ?? label(j)).join(", ");
  const effect = r.ranks[0]?.description;
  const tail = `${cap(r.rarity)} ${r.kind} Rune${jobs ? ` for ${jobs}` : ""}.`;
  return meta(`/runes/${id}`, r.name, effect ? `${effect} ${tail}` : `${r.name}: ${tail}`);
}

export function gearMeta(id: string): Metadata {
  const g = getGearById(id);
  if (!g) return {};
  const what = g.kind === "tool" ? "Rune Tool" : "Rune Armor piece";
  const job = getJob(g.job)?.name ?? label(g.job);
  return meta(`/gear/${id}`, g.name, `${g.trait ? `${g.trait.description} ` : ""}${cap(g.rarity)} ${what} for ${job}.`);
}

export function componentMeta(id: string): Metadata {
  const c = getComponentById(id);
  if (!c) return {};
  const job = getJob(c.job)?.name ?? label(c.job);
  return meta(`/components/${id}`, c.name, `${c.name}, a ${cap(c.rarity)} Component for ${job} Rune gear recipes.`);
}

export function jobMeta(id: string): Metadata {
  const j = getJob(id);
  if (!j) return {};
  return meta(`/jobs/${id}`, j.name, j.description ?? `${j.name}, a Job of Rune.`);
}

export function guideMeta(path: string, description: string): Metadata {
  const g = GUIDE_PAGES.find((p) => p.path === path);
  return meta(path, g?.title ?? path, description);
}

/** Breadcrumb structured data (JSON-LD) for an item page: Wiki > section > item. */
export function breadcrumbJsonLd(items: { name: string; path: string }[]) {
  return {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: [{ name: "Wiki", path: "/" }, ...items].map((it, i) => ({
      "@type": "ListItem",
      position: i + 1,
      name: it.name,
      item: absoluteUrl(it.path),
    })),
  };
}

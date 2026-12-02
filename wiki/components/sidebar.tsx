import Link from "next/link";
import type { Job } from "@/lib/data";
import { JobIcon } from "./job-icon";
import { SidebarNav, type NavGroup } from "./sidebar-nav";

export function Sidebar({ jobs }: { jobs: Job[] }) {
  const playable = jobs.filter((j) => j.status === "playable");
  const plannedCount = jobs.length - playable.length;

  const groups: NavGroup[] = [
    {
      title: "Guide",
      items: [
        { href: "/guide/overview", label: "Overview" },
        { href: "/guide/rarities", label: "Rarities" },
        { href: "/guide/capacity-and-ranks", label: "Capacity & Ranks" },
        { href: "/guide/rune-caches", label: "Rune Caches" },
      ],
    },
    {
      title: "Jobs",
      items: playable.map((j) => ({ href: `/jobs/${j.id}`, label: j.name, icon: <JobIcon id={j.id} /> })),
      note: plannedCount > 0 ? `${plannedCount} more planned` : undefined,
    },
    {
      title: "Browse",
      items: [
        { href: "/runes", label: "All Runes" },
        { href: "/tools", label: "Rune Tools" },
        { href: "/armor", label: "Rune Armor" },
        { href: "/quests", label: "Quests" },
      ],
    },
  ];

  return (
    <aside className="w-full shrink-0 border-b md:sticky md:top-0 md:h-screen md:w-[240px] md:overflow-y-auto md:border-b-0 md:border-r">
      <Link href="/" className="flex h-14 items-center gap-2 px-5 text-[15px] font-semibold tracking-tight">
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img src="/sprites/items/rune_codex.png" alt="" width={24} height={24} className="size-6" style={{ imageRendering: "pixelated" }} />
        Rune Wiki
      </Link>
      <SidebarNav groups={groups} />
    </aside>
  );
}

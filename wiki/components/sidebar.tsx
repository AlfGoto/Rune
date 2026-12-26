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
        { href: "/", label: "Overview" },
        { href: "/rarities", label: "Rarities" },
        { href: "/capacity-and-ranks", label: "Capacity & Ranks" },
        { href: "/rune-caches", label: "Rune Caches" },
        { href: "/cursed-runes", label: "Cursed Runes" },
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
        { href: "/gear/tools", label: "Rune Tools" },
        { href: "/gear/armor", label: "Rune Armor" },
        { href: "/quests", label: "Quests" },
      ],
    },
  ];

  return (
    <aside className="w-full shrink-0 border-b md:sticky md:top-0 md:h-screen md:w-[240px] md:overflow-y-auto md:border-b-0 md:border-r">
      <Link href="/" className="flex h-14 items-center gap-2 px-5 text-[15px] font-semibold tracking-tight">
        <span
          aria-hidden
          className="inline-block size-8 shrink-0"
          style={{
            backgroundImage: "url(/sprites/item/rune_codex.png)",
            backgroundSize: "32px auto",
            backgroundPosition: "0 0",
            backgroundRepeat: "no-repeat",
            imageRendering: "pixelated",
          }}
        />
        Rune Wiki
      </Link>
      <SidebarNav groups={groups} />
    </aside>
  );
}

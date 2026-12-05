"use client";

import Link from "next/link";
import { Suspense } from "react";
import { usePathname, useSearchParams } from "next/navigation";
import { cn } from "@/lib/utils";

export type JobTab = { id: string; label: string; content: React.ReactNode };

/** Underlined tabs, kept in the URL (`?tab=pickaxes`). The first tab is the default. */
export function JobTabs({ tabs, aside }: { tabs: JobTab[]; aside: React.ReactNode }) {
  // useSearchParams needs a Suspense boundary in a static export; the fallback shows the first tab.
  return (
    <Suspense fallback={<Body tabs={tabs} active={tabs[0].id} aside={aside} />}>
      <Picked tabs={tabs} aside={aside} />
    </Suspense>
  );
}

function Picked({ tabs, aside }: { tabs: JobTab[]; aside: React.ReactNode }) {
  const param = useSearchParams().get("tab");
  const active = tabs.find((t) => t.id === param)?.id ?? tabs[0].id;
  return <Body tabs={tabs} active={active} aside={aside} />;
}

function Body({ tabs, active, aside }: { tabs: JobTab[]; active: string; aside: React.ReactNode }) {
  const pathname = usePathname();
  return (
    <>
      <nav aria-label="Job tabs" className="mt-8 flex gap-6 border-b">
        {tabs.map((t, i) => (
          <Link
            key={t.id}
            href={i === 0 ? pathname : `${pathname}?tab=${t.id}`}
            scroll={false}
            aria-current={t.id === active ? "page" : undefined}
            className={cn(
              "-mb-px border-b-2 pb-2 text-sm",
              t.id === active
                ? "border-foreground font-medium"
                : "border-transparent text-muted-foreground hover:text-foreground",
            )}
          >
            {t.label}
          </Link>
        ))}
      </nav>
      <div className="mt-6 grid gap-10 lg:grid-cols-[minmax(0,1fr)_260px]">
        <div>{tabs.find((t) => t.id === active)?.content}</div>
        {aside}
      </div>
    </>
  );
}

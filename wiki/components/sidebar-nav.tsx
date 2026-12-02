"use client";

import type { ReactNode } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "@/lib/utils";

export type NavGroup = {
  title: string;
  items: { href: string; label: string; icon?: ReactNode }[];
  note?: string;
};

export function SidebarNav({ groups }: { groups: NavGroup[] }) {
  const pathname = usePathname();
  return (
    <nav className="flex flex-col gap-6 px-3 pb-6 pt-2">
      {groups.map((g) => (
        <div key={g.title}>
          <div className="px-2 pb-1 text-xs font-medium text-muted-foreground">{g.title}</div>
          <ul className="flex flex-col">
            {g.items.map((item) => {
              const active = pathname === item.href || pathname.startsWith(item.href + "/");
              return (
                <li key={item.href}>
                  <Link
                    href={item.href}
                    aria-current={active ? "page" : undefined}
                    className={cn(
                      "flex items-center gap-2 rounded-md px-2 py-1.5 text-sm text-muted-foreground",
                      active && "bg-muted font-medium text-foreground",
                    )}
                  >
                    {item.icon}
                    {item.label}
                  </Link>
                </li>
              );
            })}
          </ul>
          {g.note && <div className="px-2 pt-1 text-xs text-muted-foreground">{g.note}</div>}
        </div>
      ))}
    </nav>
  );
}

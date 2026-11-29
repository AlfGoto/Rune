"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

function label(segment: string) {
  return segment.replace(/-/g, " ").replace(/^\w/, (c) => c.toUpperCase());
}

export function Breadcrumb() {
  const pathname = usePathname();
  const segments = pathname.split("/").filter(Boolean);
  return (
    <nav aria-label="Breadcrumb" className="flex items-center gap-2 text-sm text-muted-foreground">
      <Link href="/" className={segments.length === 0 ? "text-foreground" : undefined}>
        Wiki
      </Link>
      {segments.map((seg, i) => {
        const href = "/" + segments.slice(0, i + 1).join("/");
        const last = i === segments.length - 1;
        return (
          <span key={href} className="flex items-center gap-2">
            <span aria-hidden>/</span>
            {last ? <span className="text-foreground">{label(seg)}</span> : <Link href={href}>{label(seg)}</Link>}
          </span>
        );
      })}
    </nav>
  );
}

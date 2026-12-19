import Link from "next/link";
import type { ReactNode } from "react";
import { JobIcon } from "@/components/job-icon";
import { JOB_TOOL, getJobArmor, getJobGearCounts, getJobQuests, getJobRunes, getJobUnlockRows, type JobDetail } from "@/lib/data";

function plural(n: number, one: string, many = `${one}s`) {
  return `${n} ${n === 1 ? one : many}`;
}

/** "runes", "quests", "xp", "armor", or the tool tab (its plural, e.g. "pickaxes"). */
export type JobTab = string;

/** Header, tabs and the Level unlocks column shared by every tab of a Job page. */
export function JobShell({
  job,
  active,
  aside,
  children,
}: {
  job: JobDetail;
  active: JobTab;
  /** Extra blocks under Level unlocks in the right column. */
  aside?: ReactNode;
  children: ReactNode;
}) {
  const runes = getJobRunes(job.id);
  const { tools, armor } = getJobGearCounts(job.id);
  const tool = JOB_TOOL[job.id];
  const counts = [
    plural(runes.length, "Rune"),
    tool && tools > 0 ? `${tools} ${tool.plural}` : null,
    armor > 0 ? plural(armor, "armor piece") : null,
  ].filter(Boolean);

  const tabs: { id: JobTab; label: string; href: string }[] = [{ id: "runes", label: "Runes", href: `/jobs/${job.id}` }];
  if (tool && tools > 0) {
    const label = tool.plural.charAt(0).toUpperCase() + tool.plural.slice(1);
    tabs.push({ id: tool.plural, label, href: `/jobs/${job.id}/${tool.plural}` });
  }
  if (getJobArmor(job.id).length > 0) tabs.push({ id: "armor", label: "Armor", href: `/jobs/${job.id}/armor` });
  if (getJobQuests(job.id)) tabs.push({ id: "quests", label: "Quests", href: `/jobs/${job.id}/quests` });
  if (job.blockXp) tabs.push({ id: "xp", label: "XP per block", href: `/jobs/${job.id}/xp` });

  const unlocks = getJobUnlockRows(job.id);

  return (
    <>
      <div className="flex items-center gap-3">
        <JobIcon id={job.id} className="size-8" />
        <h1 className="text-4xl font-semibold tracking-tight">{job.name}</h1>
      </div>
      {job.description && <p className="mt-3 max-w-2xl text-base text-muted-foreground">{job.description}</p>}
      <p className="mt-2 font-mono text-sm text-muted-foreground">{counts.join(" · ")}</p>

      <nav aria-label="Job tabs" className="mt-8 flex gap-6 border-b">
        {tabs.map((t) =>
          t.id === active ? (
            <Link key={t.id} href={t.href} aria-current="page" className="-mb-px border-b-2 border-foreground pb-2 text-sm font-medium">
              {t.label}
            </Link>
          ) : (
            <Link key={t.id} href={t.href} className="pb-2 text-sm text-muted-foreground hover:text-foreground">
              {t.label}
            </Link>
          ),
        )}
      </nav>

      <div className="mt-6 grid gap-10 lg:grid-cols-[minmax(0,1fr)_260px]">
        <div>{children}</div>
        <aside className="space-y-8">
          {unlocks.length > 0 && (
            <section>
              <h2 className="text-xl font-semibold">Level unlocks</h2>
              <ul className="mt-3 divide-y text-sm">
                {unlocks.map((u) => (
                  <li key={u.level} className="flex gap-3 py-2">
                    <span className="w-8 shrink-0 font-mono text-muted-foreground">{u.level}</span>
                    <span>{u.items.join(", ")}</span>
                  </li>
                ))}
              </ul>
              <p className="mt-3 text-sm text-muted-foreground">
                Every Job Level can give a Rune Cache, see{" "}
                <Link href="/rune-caches" className="underline hover:text-foreground">
                  Rune Caches
                </Link>
                .
              </p>
            </section>
          )}
          {aside}
        </aside>
      </div>
    </>
  );
}

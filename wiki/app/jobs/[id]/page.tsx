import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { JobArmor, JobTools } from "@/components/job-gear";
import { JobIcon } from "@/components/job-icon";
import { JobRunes, type RuneRow } from "@/components/job-runes";
import { JobTabs, type JobTab } from "@/components/job-tabs";
import {
  JOB_TOOL,
  getJob,
  getJobArmor,
  getJobGearCounts,
  getJobRunes,
  getJobTools,
  getJobs,
  type JobDetail,
  type Rune,
} from "@/lib/data";

const cap = (s: string) => s.charAt(0).toUpperCase() + s.slice(1);

export function generateStaticParams() {
  return getJobs().map((j) => ({ id: j.id }));
}

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const job = getJob((await params).id);
  return job ? { title: job.name, description: job.description } : {};
}

/** Short "Per Rank" text: the Rank I description, else the value step. */
function perRank(r: Rune): string {
  const first = r.ranks[0];
  if (first?.description) return first.description;
  const second = r.ranks[1];
  if (first?.value != null && second?.value != null) return `+${second.value - first.value} per Rank`;
  return "—";
}

function plural(n: number, one: string, many = `${one}s`) {
  return `${n} ${n === 1 ? one : many}`;
}

function blockName(key: string) {
  const s = key.replace(/_/g, " ");
  return s.charAt(0).toUpperCase() + s.slice(1);
}

/** The Job's XP rules in plain sentences. */
function goodToKnow(job: JobDetail): string[] {
  const lines = [
    "Only blocks you break yourself give Job XP. Explosions (TNT, creepers) give none.",
    "Blocks you placed give no XP. Blocks made by water or lava give none, except obsidian.",
  ];
  if (job.id === "farming") lines.push("A crop gives XP when it has grown, not when you planted it.");
  const top = Object.entries(job.blockXp ?? {}).sort((a, b) => b[1] - a[1])[0];
  if (top) lines.push(`The best block is ${blockName(top[0]).toLowerCase()}: ${top[1]} XP.`);
  if (job.accountRate != null) {
    lines.push(`Every ${job.name} XP also feeds your Account XP, at a rate of ×${job.accountRate}.`);
  }
  return lines;
}

export default async function JobPage({ params }: { params: Promise<{ id: string }> }) {
  const job = getJob((await params).id);
  if (!job) notFound();
  const planned = job.status === "planned";

  const header = (
    <div className="flex items-center gap-3">
      <JobIcon id={job.id} planned={planned} className="size-8" />
      <h1 className="text-4xl font-semibold tracking-tight">{job.name}</h1>
    </div>
  );

  if (planned) {
    return (
      <>
        {header}
        <p className="mt-3 text-base text-muted-foreground">Planned</p>
      </>
    );
  }

  const runes = getJobRunes(job.id);
  const { tools, armor } = getJobGearCounts(job.id);
  const tool = JOB_TOOL[job.id];
  const counts = [
    plural(runes.length, "Rune"),
    tool && tools > 0 ? `${tools} ${tool.plural}` : null,
    armor > 0 ? plural(armor, "armor piece") : null,
  ].filter(Boolean);

  const rows: RuneRow[] = runes.map((r) => ({
    id: r.id,
    name: r.name,
    rarity: r.rarity,
    active: r.kind === "active",
    maxRank: r.maxRank ?? null,
    perRank: perRank(r),
    fits: r.fits,
  }));

  const toolRows = getJobTools(job.id);
  const armorRows = getJobArmor(job.id);
  const tabs: JobTab[] = [{ id: "runes", label: "Runes", content: <JobRunes runes={rows} /> }];
  if (tool && toolRows.length > 0) {
    tabs.push({ id: tool.plural, label: cap(tool.plural), content: <JobTools tools={toolRows} /> });
  }
  if (armorRows.length > 0) tabs.push({ id: "armor", label: "Armor", content: <JobArmor armor={armorRows} /> });

  return (
    <>
      {header}
      {job.description && <p className="mt-3 max-w-2xl text-base text-muted-foreground">{job.description}</p>}
      <p className="mt-2 font-mono text-sm text-muted-foreground">{counts.join(" · ")}</p>

      <JobTabs
        tabs={tabs}
        aside={
          <aside>
            <h2 className="text-xl font-semibold">Good to know</h2>
            <div className="mt-3 space-y-3 text-sm text-muted-foreground">
              {goodToKnow(job).map((line) => (
                <p key={line}>{line}</p>
              ))}
            </div>
          </aside>
        }
      />
    </>
  );
}

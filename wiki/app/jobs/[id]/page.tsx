import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { JobIcon } from "@/components/job-icon";
import { JobRunes, type RuneRow } from "@/components/job-runes";
import { JobShell } from "@/components/job-shell";
import { blockName, getJob, getJobRunes, getJobs, type JobDetail, type Rune } from "@/lib/data";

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

  if (job.status === "planned") {
    return (
      <>
        <div className="flex items-center gap-3">
          <JobIcon id={job.id} planned className="size-8" />
          <h1 className="text-4xl font-semibold tracking-tight">{job.name}</h1>
        </div>
        <p className="mt-3 text-base text-muted-foreground">Planned</p>
      </>
    );
  }

  const rows: RuneRow[] = getJobRunes(job.id).map((r) => ({
    id: r.id,
    name: r.name,
    rarity: r.rarity,
    active: r.kind === "active",
    maxRank: r.maxRank ?? null,
    perRank: perRank(r),
    fits: r.fits,
  }));

  const aside = (
    <section>
      <h2 className="text-xl font-semibold">Good to know</h2>
      <div className="mt-3 space-y-3 text-sm text-muted-foreground">
        {goodToKnow(job).map((line) => (
          <p key={line}>{line}</p>
        ))}
      </div>
    </section>
  );

  return (
    <JobShell job={job} active="runes" aside={aside}>
      <JobRunes runes={rows} />
    </JobShell>
  );
}

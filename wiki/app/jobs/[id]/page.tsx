import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { JobIcon } from "@/components/job-icon";
import { jobMeta } from "@/lib/seo";
import { JobRunes, type RuneRow } from "@/components/job-runes";
import { JobShell } from "@/components/job-shell";
import { getJob, getJobRunes, getJobs, type Rune } from "@/lib/data";
import { goodToKnow } from "@/lib/job-xp-text";

export function generateStaticParams() {
  return getJobs().map((j) => ({ id: j.id }));
}

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  return jobMeta((await params).id);
}

/** Short "Per Rank" text: the Rank I description, else the value step. */
function perRank(r: Rune): string {
  const first = r.ranks[0];
  if (first?.description) return first.description;
  const second = r.ranks[1];
  if (first?.value != null && second?.value != null) return `+${second.value - first.value} per Rank`;
  return "—";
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

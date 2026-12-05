import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RarityGem } from "@/components/rarity-gem";
import { JobShell } from "@/components/job-shell";
import { getJob, getJobQuests, getJobs } from "@/lib/data";

export function generateStaticParams() {
  return getJobs()
    .filter((j) => getJobQuests(j.id))
    .map((j) => ({ id: j.id }));
}

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const job = getJob((await params).id);
  return job ? { title: `${job.name} Quests` } : {};
}

export default async function JobQuestsPage({ params }: { params: Promise<{ id: string }> }) {
  const job = getJob((await params).id);
  const quests = job ? getJobQuests(job.id) : undefined;
  if (!job || !quests) notFound();

  const { tiers, questTypes, rerollTokens } = quests;
  const gated = tiers.filter((t) => t.minJobLevel > 1);

  return (
    <JobShell job={job} active="quests">
      <h2 className="text-xl font-semibold">Quests</h2>
      <div className="mt-3 max-w-2xl space-y-2 text-sm text-muted-foreground">
        <p>
          {job.name} gives Quests from Job Level {quests.questMinJobLevel}. You always have 3 active Quests.
        </p>
        <p>
          {gated.map((t) => `${t.name} Quests need Job Level ${t.minJobLevel}`).join(". ")}
          {gated.length > 0 ? "." : ""} The Tier multiplies the size of the objective.
        </p>
        <p>
          A Reroll Token replaces one active Quest. You earn {rerollTokens.earnedPerWorldDay} per world day and can hold up to{" "}
          {rerollTokens.maxTokens}.
        </p>
      </div>

      <div className="mt-6 overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b text-muted-foreground">
              <th className="py-2 pr-4 font-normal">Quest Type</th>
              {tiers.map((t) => (
                <th key={t.tier} className="py-2 pr-4 font-medium" style={{ color: `var(--r-${t.tier})` }}>
                  <span className="inline-flex items-center gap-1.5">
                    <RarityGem id={t.tier} />
                    {t.name}
                  </span>
                </th>
              ))}
            </tr>
            <tr className="border-b text-xs text-muted-foreground">
              <th className="py-1.5 pr-4 font-normal">Job Level needed</th>
              {tiers.map((t) => (
                <th key={t.tier} className="py-1.5 pr-4 font-mono font-normal">
                  {t.minJobLevel}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {questTypes.map((q) => (
              <tr key={q.id} className="border-b">
                <td className="py-2 pr-4">{q.name}</td>
                {tiers.map((t) => (
                  <td key={t.tier} className="py-2 pr-4 font-mono">
                    {q.objective.find((o) => o.tier === t.tier)?.target ?? "—"}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </JobShell>
  );
}

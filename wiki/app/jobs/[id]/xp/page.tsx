import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { JobShell } from "@/components/job-shell";
import { blockName, getJob, getJobs, type JobFull } from "@/lib/data";
import { isBlockJob, xpLines } from "@/lib/job-xp-text";

const CURVE_LEVELS = [5, 10, 15, 20, 25, 50, 100];

/** Multiplier rules that are not a row of the table. Plain sentences, per Job. */
const MULTIPLIERS: Record<string, string[]> = {
  mining: ["Deepslate ores give ×1.25 the XP of their stone version."],
  woodcutting: ["Logs grown with bone meal give ×0.25 XP."],
  farming: ["Crops grown with bone meal give ×0.25 XP."],
};

export function generateStaticParams() {
  return getJobs()
    .filter((j) => getJob(j.id)?.blockXp)
    .map((j) => ({ id: j.id }));
}

export async function generateMetadata({ params }: { params: Promise<{ id: string }> }): Promise<Metadata> {
  const job = getJob((await params).id);
  return job ? { title: `${job.name} ${isBlockJob(job) ? "XP per block" : "XP"}` } : {};
}

const fmt = (n: number) => n.toLocaleString("en-US", { maximumFractionDigits: 2 });

export default async function JobXpPage({ params }: { params: Promise<{ id: string }> }) {
  const job = getJob((await params).id) as JobFull | undefined;
  if (!job || !job.blockXp) notFound();

  const blocks = isBlockJob(job);
  const rows = Object.entries(job.blockXp).sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]));
  const mobRows = Object.entries(job.xpRules?.mobXp ?? {}).sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]));
  const curve = (job.levels ?? []).filter((x) => CURVE_LEVELS.includes(x.level));

  return (
    <JobShell job={job} active="xp">
      {blocks ? (
        <>
          <h2 className="text-xl font-semibold">XP per block</h2>
          <div className="mt-3 max-w-2xl space-y-2 text-sm text-muted-foreground">
            {(MULTIPLIERS[job.id] ?? []).map((line) => (
              <p key={line}>{line}</p>
            ))}
            {job.id === "farming" ? (
              <p>Crops count when they grow, not when planted.</p>
            ) : (
              <p>Blocks you placed give 0 XP. Obsidian is the exception.</p>
            )}
            <p>Blocks made by water or lava (cobblestone, stone or basalt generators) give 0 XP. Obsidian is the exception.</p>
            <p>Blocks broken by TNT or creepers give 0 XP.</p>
          </div>

          <table className="mt-6 w-full max-w-md text-left text-sm">
            <thead>
              <tr className="border-b text-muted-foreground">
                <th className="py-2 pr-4 font-normal">Block</th>
                <th className="py-2 text-right font-normal">XP</th>
              </tr>
            </thead>
            <tbody>
              {rows.map(([key, xp]) => (
                <tr key={key} className="border-b">
                  <td className="py-1.5 pr-4">{blockName(key)}</td>
                  <td className="py-1.5 text-right font-mono">{fmt(xp)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </>
      ) : (
        <>
          <h2 className="text-xl font-semibold">How {job.name} gives XP</h2>
          <ul className="mt-3 max-w-2xl list-disc space-y-2 pl-5 text-sm text-muted-foreground">
            {xpLines(job).map((line) => (
              <li key={line}>{line}</li>
            ))}
          </ul>
          {mobRows.length > 0 && (
            <table className="mt-6 w-full max-w-md text-left text-sm">
              <thead>
                <tr className="border-b text-muted-foreground">
                  <th className="py-2 pr-4 font-normal">Mob</th>
                  <th className="py-2 text-right font-normal">Base XP</th>
                </tr>
              </thead>
              <tbody>
                {mobRows.map(([key, xp]) => (
                  <tr key={key} className="border-b">
                    <td className="py-1.5 pr-4">{blockName(key)}</td>
                    <td className="py-1.5 text-right font-mono">{fmt(xp)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </>
      )}

      {curve.length > 0 && (
        <>
          <h2 className="mt-10 text-xl font-semibold">Level curve</h2>
          <table className="mt-3 w-full max-w-xs text-left text-sm">
            <thead>
              <tr className="border-b text-muted-foreground">
                <th className="py-2 pr-4 font-normal">Level</th>
                <th className="py-2 text-right font-normal">Total XP</th>
              </tr>
            </thead>
            <tbody>
              {curve.map((l) => (
                <tr key={l.level} className="border-b">
                  <td className="py-1.5 pr-4 font-mono">{l.level}</td>
                  <td className="py-1.5 text-right font-mono">{Math.round(l.totalXp).toLocaleString("en-US")}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </>
      )}
    </JobShell>
  );
}

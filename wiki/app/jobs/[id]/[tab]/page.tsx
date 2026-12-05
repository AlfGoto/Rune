import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { JobArmor, JobTools } from "@/components/job-gear";
import { JobShell } from "@/components/job-shell";
import { JOB_TOOL, getJob, getJobArmor, getJobTools, getJobs } from "@/lib/data";

export const dynamicParams = false;

const cap = (s: string) => s.charAt(0).toUpperCase() + s.slice(1);

/** The tool tab (`pickaxes`, `axes`…) and `armor`, for each Job that has them. */
function tabsOf(jobId: string): string[] {
  const tool = JOB_TOOL[jobId];
  const tabs: string[] = [];
  if (tool && getJobTools(jobId).length > 0) tabs.push(tool.plural);
  if (getJobArmor(jobId).length > 0) tabs.push("armor");
  return tabs;
}

export function generateStaticParams() {
  return getJobs().flatMap((j) => tabsOf(j.id).map((tab) => ({ id: j.id, tab })));
}

export async function generateMetadata({ params }: { params: Promise<{ id: string; tab: string }> }): Promise<Metadata> {
  const { id, tab } = await params;
  const job = getJob(id);
  return job ? { title: `${job.name} ${cap(tab)}` } : {};
}

export default async function JobGearPage({ params }: { params: Promise<{ id: string; tab: string }> }) {
  const { id, tab } = await params;
  const job = getJob(id);
  if (!job || !tabsOf(id).includes(tab)) notFound();

  return (
    <JobShell job={job} active={tab}>
      {tab === "armor" ? <JobArmor armor={getJobArmor(id)} /> : <JobTools tools={getJobTools(id)} />}
    </JobShell>
  );
}

import { getJob, getJobs } from "@/lib/data";
import { OG_CONTENT_TYPE, OG_SIZE, ogImage } from "@/lib/og";

export const dynamic = "force-static";
export const size = OG_SIZE;
export const contentType = OG_CONTENT_TYPE;
export const alt = "Job";

export function generateStaticParams() {
  return getJobs().map((j) => ({ id: j.id }));
}

export default async function Image({ params }: { params: Promise<{ id: string }> }) {
  const j = getJob((await params).id);
  return ogImage({ title: j?.name ?? "Job", subtitle: j?.status === "planned" ? "Job (planned)" : "Job" });
}

import Link from "next/link";
import { JobIcon } from "@/components/job-icon";
import { RuneIcon } from "@/components/rune-icon";
import { RarityGem } from "@/components/rarity-gem";
import { SearchTrigger } from "@/components/search-trigger";
import { getJobs } from "@/lib/data";

export default function Home() {
  const jobs = getJobs();
  return (
    <>
      <h1 className="text-[44px] font-semibold leading-tight tracking-[-0.025em]">Rune Wiki</h1>
      <p className="mt-3 max-w-xl text-base text-muted-foreground">
        Every Job, Rune, tool, armor piece and Quest of Rune. Generated from the plugin, so it always matches the game.
      </p>
      <SearchTrigger />
      {/* Temporary: one Rune strip to check the sprites (Veinminer shows a gold III). */}
      <div className="mt-8 flex items-center gap-3">
        <RuneIcon id="veinminer" rarity="legendary" maxRank={3} scale={4} />
        <RarityGem id="legendary" />
      </div>
      <h2 className="mt-12 text-xl font-semibold">Jobs</h2>
      <ul className="mt-4 grid grid-cols-2 gap-x-6 gap-y-2 md:grid-cols-4">
        {jobs.map((job) => (
          <li key={job.id} className={job.status === "planned" ? "opacity-55" : undefined}>
            <Link href={`/jobs/${job.id}`} className="inline-flex items-center gap-2 text-link hover:underline">
              <JobIcon id={job.id} planned={job.status === "planned"} />
              {job.name}
            </Link>
          </li>
        ))}
      </ul>
    </>
  );
}

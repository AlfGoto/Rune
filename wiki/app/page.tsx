import Link from "next/link";
import { ItemSprite, RarityName } from "@/components/gear-parts";
import { JobIcon } from "@/components/job-icon";
import { RuneIcon } from "@/components/rune-icon";
import { getGear, getJobs, getRarities, getRunes } from "@/lib/data";

// Hand-written prose. Every number on the page is read from the JSON.
const STEPS = [
  { title: "Play a Job", text: "Mine, cut, dig and harvest. Those actions earn Job XP, and Job Levels unlock recipes, Blueprints and Rune Caches." },
  { title: "Grow your Account", text: "Every Job feeds one Account Level. It raises your Capacity, the room you have for Runes." },
  { title: "Install Runes", text: "Put Runes in your tools, your armor and yourself. Your Loadout fits within its Capacity." },
];

export default function Home() {
  const jobs = getJobs();
  const runes = getRunes();
  const gear = getGear();
  const rarities = getRarities();
  const pickaxes = gear.filter((g) => g.kind === "tool" && g.toolType === "pickaxe");
  const armor = gear.filter((g) => g.kind === "armor");
  const playable = jobs.filter((j) => j.status === "playable");

  const runeOf = (rarity: string) => runes.find((x) => x.rarity === rarity && x.maxRank != null);

  // A plain row of sprites: one pickaxe and one Rune per Rarity.
  const sprites = rarities.flatMap((r) => {
    const tool = pickaxes.find((t) => t.rarity === r.id && t.category === "standard") ?? pickaxes.find((t) => t.rarity === r.id);
    const rune = runeOf(r.id);
    return [
      tool && <ItemSprite key={`t-${tool.id}`} id={tool.id} scale={3} />,
      rune && <RuneIcon key={`r-${rune.id}`} id={rune.id} rarity={r.id} maxRank={rune.maxRank} scale={3} />,
    ];
  });

  return (
    <>
      <h1 className="text-[32px] font-semibold leading-tight tracking-[-0.025em] sm:text-[44px]">
        Every Job, Rune and tool in Rune.
      </h1>
      <p className="mt-3 max-w-xl text-base text-muted-foreground">
        This wiki is rebuilt from the plugin on every release, so it always matches the game.
      </p>
      <div className="mt-8 flex h-12 max-w-2xl items-center gap-3 rounded-lg border px-4">
        <input
          type="search"
          aria-label="Search the wiki"
          placeholder="Search Runes, tools, Jobs…"
          className="h-full min-w-0 flex-1 bg-transparent text-base outline-none placeholder:text-muted-foreground"
        />
        <kbd className="hidden font-mono text-xs text-muted-foreground sm:inline">⌘K</kbd>
      </div>
      <p className="mt-4 text-sm text-muted-foreground">
        <span className="font-mono">{runes.length}</span> Runes · <span className="font-mono">{pickaxes.length}</span> pickaxes ·{" "}
        <span className="font-mono">{armor.length}</span> armor pieces · <span className="font-mono">{playable.length}</span> of{" "}
        <span className="font-mono">{jobs.length}</span> Jobs playable
      </p>
      <div className="mt-8 flex flex-wrap items-center gap-x-5 gap-y-3">{sprites}</div>

      <h2 className="mt-16 text-xl font-semibold">Jobs</h2>
      <ul className="mt-4 grid grid-cols-1 gap-x-6 gap-y-5 sm:grid-cols-2 lg:grid-cols-4">
        {jobs.map((job) => {
          const planned = job.status === "planned";
          return (
            <li key={job.id} className={planned ? "opacity-55" : undefined}>
              <Link href={`/jobs/${job.id}`} className="group block">
                <span className="flex items-center gap-2 font-medium group-hover:underline">
                  <JobIcon id={job.id} planned={planned} />
                  {job.name}
                </span>
                <span className="mt-1 block text-sm text-muted-foreground">{planned ? "Planned" : job.description}</span>
              </Link>
            </li>
          );
        })}
      </ul>

      <h2 className="mt-16 text-xl font-semibold">How progression works</h2>
      <ol className="mt-4 grid gap-x-8 gap-y-6 md:grid-cols-3">
        {STEPS.map((s, i) => (
          <li key={s.title} className="border-t pt-4">
            <span className="font-mono text-sm text-muted-foreground">{i + 1}</span>
            <h3 className="mt-1 font-semibold">{s.title}</h3>
            <p className="mt-1 text-sm text-muted-foreground">{s.text}</p>
          </li>
        ))}
      </ol>

      <h2 className="mt-16 text-xl font-semibold">Rarities</h2>
      <div className="mt-4 grid grid-cols-2 gap-x-6 gap-y-8 sm:grid-cols-3 lg:grid-cols-5">
        {rarities.map((r) => {
          const rune = runeOf(r.id);
          return (
            <div key={r.id}>
              <div className="flex items-center gap-3">
                {rune && <RuneIcon id={rune.id} rarity={r.id} maxRank={rune.maxRank} scale={2} />}
                <ItemSprite id={`rune_cache_${r.id}`} scale={2} />
              </div>
              <div className="mt-3">
                <RarityName id={r.id} />
              </div>
              <div className="mt-1 text-sm text-muted-foreground">
                Tool Capacity <span className="font-mono text-foreground">{r.toolCapacity}</span>
              </div>
            </div>
          );
        })}
      </div>
      <p className="mt-6 text-sm">
        <Link href="/rarities" className="text-link hover:underline">
          Read the Rarities guide →
        </Link>
      </p>
    </>
  );
}

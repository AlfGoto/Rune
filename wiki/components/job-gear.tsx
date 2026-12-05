import Link from "next/link";
import { RarityName, ItemSprite, humanize, RARITY_TEXT } from "@/components/gear-parts";
import { getJob, RARITY_IDS, type Gear } from "@/lib/data";
import { buildUpgradeLines } from "@/lib/upgrade-lines";
import { cn } from "@/lib/utils";

function Piece({ gear }: { gear: Gear }) {
  return (
    <Link href={`/gear/${gear.id}`} className="inline-flex items-center gap-2 hover:underline">
      <ItemSprite id={gear.id} scale={2} />
      <span>
        <span className="font-medium">{gear.name}</span>{" "}
        <span className={cn("text-xs", RARITY_TEXT[gear.rarity])}>{humanize(gear.rarity)}</span>
      </span>
    </Link>
  );
}

function unlockText(g: Gear) {
  const u = g.unlock;
  const jobName = (id: string) => getJob(id)?.name ?? humanize(id);
  if (u.type === "job_level") {
    return `${g.category === "fused_relic" ? "Fuse, " : ""}${jobName(u.job)} ${u.level}`;
  }
  if (u.type === "blueprint") {
    const m = u.milestones[0];
    return m ? `Blueprint (${jobName(m.job)} ${m.level})` : "Blueprint";
  }
  return "Relic";
}

/** The tool tab: Upgrade lines, then every tool. */
export function JobTools({ tools }: { tools: Gear[] }) {
  const { lines, standalone } = buildUpgradeLines(tools);
  return (
    <div>
      <h2 className="text-xl font-semibold">Upgrade lines</h2>
      <ul className="mt-3 divide-y border-y">
        {lines.map((line) => (
          <li key={line.label + line.steps[0][0].id} className="flex flex-wrap items-center gap-x-4 gap-y-2 py-3">
            <span className="w-24 shrink-0 text-xs font-medium uppercase tracking-wide text-muted-foreground">
              {line.label}
            </span>
            <span className="flex flex-wrap items-center gap-x-3 gap-y-2 text-sm">
              {line.steps.map((step, i) => (
                <span key={step.map((g) => g.id).join("+")} className="flex flex-wrap items-center gap-x-3 gap-y-2">
                  {i > 0 && <span className="text-muted-foreground">→</span>}
                  {step.map((g, j) => (
                    <span key={g.id} className="flex items-center gap-3">
                      {j > 0 && <span className="text-muted-foreground">+</span>}
                      <Piece gear={g} />
                    </span>
                  ))}
                </span>
              ))}
            </span>
          </li>
        ))}
        {standalone.length > 0 && (
          <li className="flex flex-wrap items-center gap-x-4 gap-y-2 py-3">
            <span className="w-24 shrink-0 text-xs font-medium uppercase tracking-wide text-muted-foreground">
              Standalone
            </span>
            <span className="flex flex-wrap items-center gap-x-6 gap-y-2 text-sm">
              {standalone.map((g) => (
                <Piece key={g.id} gear={g} />
              ))}
            </span>
          </li>
        )}
      </ul>

      <h2 className="mt-10 text-xl font-semibold">All {tools.length} tools</h2>
      <div className="mt-3 overflow-x-auto">
        <table className="w-full min-w-[760px] border-collapse text-left text-sm">
          <thead>
            <tr className="border-b text-xs text-muted-foreground">
              <th className="py-2 pr-4 font-normal">Tool</th>
              <th className="py-2 pr-4 font-normal">Rarity</th>
              <th className="py-2 pr-4 font-normal">Unlock</th>
              <th className="py-2 pr-4 font-normal">Harvest Tier</th>
              <th className="py-2 pr-4 font-normal">Capacity</th>
              <th className="py-2 font-normal">Trait</th>
            </tr>
          </thead>
          <tbody>
            {tools.map((g) => (
              <tr key={g.id} className="border-b">
                <td className="py-2 pr-4">
                  <Link href={`/gear/${g.id}`} className="inline-flex items-center gap-3 hover:underline">
                    <ItemSprite id={g.id} scale={2} />
                    <span className="font-medium">{g.name}</span>
                  </Link>
                </td>
                <td className="py-2 pr-4">
                  <RarityName id={g.rarity} />
                </td>
                <td className="py-2 pr-4 text-muted-foreground">{unlockText(g)}</td>
                <td className="py-2 pr-4">{g.harvestTier ? humanize(g.harvestTier) : "—"}</td>
                <td className="py-2 pr-4 font-mono">{g.capacity}</td>
                <td className="py-2 text-muted-foreground">{g.trait.description}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

const SLOTS = ["helmet", "chestplate", "leggings", "boots"];

/** The Armor tab: slot rows × Rarity columns. */
export function JobArmor({ armor }: { armor: Gear[] }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[820px] border-collapse text-left text-sm">
        <thead>
          <tr className="border-b text-xs text-muted-foreground">
            <th className="py-2 pr-4 font-normal">Slot</th>
            {RARITY_IDS.map((r) => (
              <th key={r} className="py-2 pr-4 font-normal">
                <RarityName id={r} />
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {SLOTS.map((slot) => (
            <tr key={slot} className="border-b align-top">
              <th scope="row" className="py-3 pr-4 font-normal text-muted-foreground">
                {humanize(slot)}
              </th>
              {RARITY_IDS.map((r) => {
                const g = armor.find((a) => a.slot === slot && a.rarity === r);
                return (
                  <td key={r} className="py-3 pr-4">
                    {g ? (
                      <Link href={`/gear/${g.id}`} className="inline-flex items-center gap-2 hover:underline">
                        <ItemSprite id={g.id} scale={2} />
                        <span className={cn("font-medium", RARITY_TEXT[g.rarity])}>{g.name}</span>
                      </Link>
                    ) : (
                      <span className="text-muted-foreground">—</span>
                    )}
                  </td>
                );
              })}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

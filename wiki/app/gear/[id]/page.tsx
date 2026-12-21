import type { Metadata } from "next";
import { notFound } from "next/navigation";
import {
  Facts,
  HowToGet,
  ItemSprite,
  RARITY_TEXT,
  RarityName,
  RecipeList,
  RefRow,
  Section,
  humanize,
} from "@/components/gear-parts";
import { JobIcon } from "@/components/job-icon";
import { JsonLd } from "@/components/json-ld";
import { getGear, getGearById, getJob, getRarity } from "@/lib/data";
import { breadcrumbJsonLd, gearMeta } from "@/lib/seo";

type Props = { params: Promise<{ id: string }> };

export function generateStaticParams() {
  return getGear().map((g) => ({ id: g.id }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  return gearMeta((await params).id);
}

const CATEGORY: Record<string, string> = {
  standard: "",
  craftable_legendary: "Craftable Legendary",
  relic: "Relic",
  fused_relic: "Fused Relic",
};

export default async function GearPage({ params }: Props) {
  const { id } = await params;
  const gear = getGearById(id);
  if (!gear) notFound();

  const job = getJob(gear.job);
  const rarity = getRarity(gear.rarity);
  const type = gear.kind === "tool" ? humanize(gear.toolType ?? "tool") : humanize(gear.slot ?? "armor");
  const category = CATEGORY[gear.category];

  const rows: [string, React.ReactNode][] = [
    ["Rarity", <RarityName key="r" id={gear.rarity} />],
  ];
  if (gear.kind === "tool") {
    rows.push(["Harvest Tier", humanize(gear.harvestTier ?? "stone")]);
    if (gear.speed !== undefined) rows.push(["Speed", <span className="font-mono">{gear.speed}</span>]);
    rows.push(["Durability", <span className="font-mono">{gear.durability}</span>]);
  } else {
    if (gear.protection !== undefined) rows.push(["Protection", <span className="font-mono">{gear.protection}</span>]);
    if (gear.toughness) rows.push(["Toughness", <span className="font-mono">{gear.toughness}</span>]);
    rows.push(["Durability", <span className="font-mono">{gear.durability}</span>]);
  }
  rows.push([
    "Capacity",
    <span key="c" className="font-mono">
      {gear.capacity}
      {gear.mastery?.enabled && (
        <span className="font-sans text-muted-foreground">
          {" "}
          (+1 per {gear.mastery.actionsPerCapacity} {gear.mastery.counts}, up to +{gear.mastery.maxBonus})
        </span>
      )}
    </span>,
  ]);
  rows.push(["Rune slots", <span className="font-mono">{gear.runeSlots}</span>]);

  return (
    <>
      <JsonLd
        data={breadcrumbJsonLd([
          { name: job?.name ?? humanize(gear.job), path: `/jobs/${gear.job}` },
          { name: gear.name, path: `/gear/${gear.id}` },
        ])}
      />
      <div className="flex items-center gap-4">
        <ItemSprite id={gear.id} scale={3} />
        <div>
          <h1 className="text-4xl font-semibold tracking-tight">
            <span className={RARITY_TEXT[gear.rarity]}>{gear.name}</span>
          </h1>
          <p className="mt-1 flex items-center gap-2 text-sm text-muted-foreground">
            <JobIcon id={gear.job} planned={job?.status === "planned"} />
            {job?.name ?? humanize(gear.job)} · {type}
            {category && <> · {category}</>}
          </p>
        </div>
      </div>

      <Facts rows={rows} />
      {rarity && (
        <p className="mt-3 text-xs text-muted-foreground">
          Base {rarity.name} Capacity is {rarity.toolCapacity}; the Trait can change it.
        </p>
      )}

      {gear.trait && (
        <Section title={`Trait: ${gear.trait.name}`}>
          <p className="mt-3 text-sm">{gear.trait.description}</p>
        </Section>
      )}

      <Section title="How to get it">
        <HowToGet unlock={gear.unlock} category={gear.category} />
      </Section>

      {gear.recipe && (
        <Section title="Recipe">
          <RecipeList recipe={gear.recipe} />
        </Section>
      )}

      {(gear.upgradesFrom.length > 0 || gear.upgradesInto.length > 0) && (
        <Section title="Upgrade">
          <RefRow label="Upgrades from" refs={gear.upgradesFrom} />
          <RefRow label="Upgrades into" refs={gear.upgradesInto} />
        </Section>
      )}
    </>
  );
}

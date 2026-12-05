import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Facts, HowToGet, ItemSprite, RARITY_TEXT, RarityName, RecipeList, RefRow, Section, humanize } from "@/components/gear-parts";
import { JobIcon } from "@/components/job-icon";
import { getComponentById, getComponents, getJob } from "@/lib/data";

type Props = { params: Promise<{ id: string }> };

export function generateStaticParams() {
  return getComponents().map((c) => ({ id: c.id }));
}

export const dynamicParams = false;

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { id } = await params;
  const c = getComponentById(id);
  if (!c) return {};
  const title = `${c.name} · Rune Wiki`;
  const description = `${c.name}, a Component used in Rune gear recipes.`;
  return { title, description, openGraph: { title, description } };
}

export default async function ComponentPage({ params }: Props) {
  const { id } = await params;
  const c = getComponentById(id);
  if (!c) notFound();
  const job = getJob(c.job);

  return (
    <>
      <div className="flex items-center gap-4">
        <ItemSprite id={c.id} scale={3} />
        <div>
          <h1 className="text-4xl font-semibold tracking-tight">
            <span className={RARITY_TEXT[c.rarity]}>{c.name}</span>
          </h1>
          <p className="mt-1 flex items-center gap-2 text-sm text-muted-foreground">
            <JobIcon id={c.job} planned={job?.status === "planned"} />
            {job?.name ?? humanize(c.job)} · Component
          </p>
        </div>
      </div>

      <Facts rows={[["Rarity", <RarityName key="r" id={c.rarity} />]]} />

      <Section title="How to get it">
        <HowToGet unlock={c.unlock} />
      </Section>

      {c.recipe && (
        <Section title="Recipe">
          <RecipeList recipe={c.recipe} />
        </Section>
      )}

      {c.usedBy.length > 0 && (
        <Section title="Used by">
          <RefRow label={`${c.usedBy.length} recipes`} refs={c.usedBy} />
        </Section>
      )}
    </>
  );
}

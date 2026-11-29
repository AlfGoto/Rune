import { dataFiles } from "./data.generated";

// The only place that reads wiki/data/**. The files are bundled at build time through
// lib/data.generated.ts (see scripts/generate-data-index.mjs): no fs at runtime.

export type Job = {
  id: string;
  name: string;
  description?: string;
  status: "playable" | "planned";
};

/** Every JSON file of one data/ folder (e.g. "jobs"), not recursive. */
function readDir<T>(dir: string): T[] {
  const prefix = `${dir}/`;
  return Object.entries(dataFiles)
    .filter(([file]) => file.startsWith(prefix) && !file.slice(prefix.length).includes("/"))
    .map(([, data]) => data as T);
}

/** All Jobs, sorted by name. */
export function getJobs(): Job[] {
  return readDir<Job>("jobs").sort((a, b) => a.name.localeCompare(b.name));
}

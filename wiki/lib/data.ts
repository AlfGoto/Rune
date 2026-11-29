import fs from "node:fs";
import path from "node:path";

// The only place that reads wiki/data/** (build time). Pages use these functions.

const DATA_DIR = path.join(process.cwd(), "data");

export type Job = {
  id: string;
  name: string;
  description?: string;
  status: "playable" | "planned";
};

function readJson<T>(...parts: string[]): T {
  return JSON.parse(fs.readFileSync(path.join(DATA_DIR, ...parts), "utf8")) as T;
}

/** All Jobs, sorted by name. */
export function getJobs(): Job[] {
  const dir = path.join(DATA_DIR, "jobs");
  return fs
    .readdirSync(dir)
    .filter((f) => f.endsWith(".json"))
    .map((f) => readJson<Job>("jobs", f))
    .sort((a, b) => a.name.localeCompare(b.name));
}

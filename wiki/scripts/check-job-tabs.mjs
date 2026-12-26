// After `next build`: every /jobs/<id>/<tab> link and item link (gear, components, runes) on a Job page must have a built page.
// And a playable Job must show its Runes, and a tab for its tools and its armor when the data has some.
import { existsSync, readdirSync, readFileSync } from "node:fs";

const dir = ".next/server/app/jobs";
const dataJobs = (kind) => new Set(readdirSync(`data/${kind}`).map((f) => JSON.parse(readFileSync(`data/${kind}/${f}`, "utf8")).job));
const toolJobs = dataJobs("tools");
const armorJobs = dataJobs("armor");
const missing = [];
const empty = [];
let links = 0;
for (const f of readdirSync(dir).filter((f) => f.endsWith(".html"))) {
  const id = f.slice(0, -5);
  const html = readFileSync(`${dir}/${f}`, "utf8");
  // Unlock links to item pages (/gear, /components, /runes) must exist too.
  for (const m of new Set([...html.matchAll(/href="\/((?:gear|components|runes)\/[a-z0-9_-]+)"/g)].map((m) => m[1]))) {
    links++;
    if (!existsSync(`.next/server/app/${m}.html`)) missing.push(`/${m} (from /jobs/${id})`);
  }
  const tabs = new Set([...html.matchAll(new RegExp(`href="/jobs/${id}/([a-z_-]+)"`, "g"))].map((m) => m[1]));
  const job = JSON.parse(readFileSync(`data/jobs/${id}.json`, "utf8"));
  if (job.status === "playable") {
    if (!/href="\/runes\/[a-z0-9_-]+"/.test(html)) empty.push(`/jobs/${id} shows no Rune`);
    if (toolJobs.has(id) && ![...tabs].some((t) => !["armor", "quests", "xp"].includes(t))) {
      empty.push(`/jobs/${id} has tools in the data but no tool tab`);
    }
    if (armorJobs.has(id) && !tabs.has("armor")) empty.push(`/jobs/${id} has armor in the data but no Armor tab`);
  }
  for (const tab of tabs) {
    links++;
    if (!existsSync(`${dir}/${id}/${tab}.html`)) missing.push(`/jobs/${id}/${tab}`);
  }
}
if (missing.length) {
  console.error(`Job tab links with no built page:\n${missing.join("\n")}`);
  process.exit(1);
}
if (empty.length) {
  console.error(`Playable Jobs with missing content:\n${empty.join("\n")}`);
  process.exit(1);
}
if (links === 0) {
  console.error("No /jobs/<id>/<tab> links found in the build output: the check checked nothing.");
  process.exit(1);
}
console.log(`job tabs: ${links} links, all have a page`);

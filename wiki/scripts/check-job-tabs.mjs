// After `next build`: every /jobs/<id>/<tab> link on a Job page must have a built page.
import { existsSync, readdirSync, readFileSync } from "node:fs";

const dir = ".next/server/app/jobs";
const missing = [];
let links = 0;
for (const f of readdirSync(dir).filter((f) => f.endsWith(".html"))) {
  const id = f.slice(0, -5);
  const html = readFileSync(`${dir}/${f}`, "utf8");
  const tabs = new Set([...html.matchAll(new RegExp(`href="/jobs/${id}/([a-z_-]+)"`, "g"))].map((m) => m[1]));
  for (const tab of tabs) {
    links++;
    if (!existsSync(`${dir}/${id}/${tab}.html`)) missing.push(`/jobs/${id}/${tab}`);
  }
}
if (missing.length) {
  console.error(`Job tab links with no built page:\n${missing.join("\n")}`);
  process.exit(1);
}
if (links === 0) {
  console.error("No /jobs/<id>/<tab> links found in the build output: the check checked nothing.");
  process.exit(1);
}
console.log(`job tabs: ${links} links, all have a page`);

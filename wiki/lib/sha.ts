import { execSync } from "node:child_process";

/** Short commit the wiki is built from: Cloudflare variable, else git, else "dev". */
export function shortSha(): string {
  const cf = process.env.WORKERS_CI_COMMIT_SHA;
  if (cf) return cf.slice(0, 7);
  try {
    const out = execSync("git rev-parse --short HEAD", {
      stdio: ["ignore", "pipe", "ignore"],
    })
      .toString()
      .trim();
    if (out) return out;
  } catch {
    // not a git checkout
  }
  return "dev";
}

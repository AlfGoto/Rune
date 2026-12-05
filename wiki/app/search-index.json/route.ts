import { buildSearchIndex } from "@/lib/search";

// Static: written once at build time as /search-index.json.
export const dynamic = "force-static";

export function GET() {
  return Response.json(buildSearchIndex());
}

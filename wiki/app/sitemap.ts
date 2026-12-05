import type { MetadataRoute } from "next";
import { allPaths } from "@/lib/seo";
import { absoluteUrl } from "@/lib/site";

export const dynamic = "force-static";

export default function sitemap(): MetadataRoute.Sitemap {
  return allPaths().map((path) => ({ url: absoluteUrl(path) }));
}

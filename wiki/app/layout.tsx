import type { Metadata } from "next";
import { GeistSans } from "geist/font/sans";
import { GeistMono } from "geist/font/mono";
import "./globals.css";
import { Sidebar } from "@/components/sidebar";
import { Header } from "@/components/header";
import { SearchDialog } from "@/components/search-dialog";
import { getJobs } from "@/lib/data";
import { shortSha } from "@/lib/sha";
import { SITE_NAME, SITE_URL } from "@/lib/site";

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: { default: SITE_NAME, template: `%s — ${SITE_NAME}` },
  description: "Every Job, Rune, tool, armor piece and Quest of Rune, generated from the plugin.",
  // Every other page sets its own canonical; this one is the Home page's.
  alternates: { canonical: "/" },
  openGraph: { type: "website", siteName: SITE_NAME },
  twitter: { card: "summary_large_image" },
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  const jobs = getJobs();
  const sha = shortSha();
  return (
    <html lang="en" className={`${GeistSans.variable} ${GeistMono.variable}`}>
      <body className="antialiased">
        <div className="flex min-h-screen flex-col md:flex-row">
          <Sidebar jobs={jobs} />
          <div className="flex min-w-0 flex-1 flex-col">
            <Header sha={sha} />
            <main className="mx-auto w-full max-w-[1120px] flex-1 px-6 pb-16 pt-10 md:px-10 md:pt-14">
              {children}
            </main>
          </div>
        </div>
        <SearchDialog />
      </body>
    </html>
  );
}

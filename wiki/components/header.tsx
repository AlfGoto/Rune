import { Breadcrumb } from "./breadcrumb";

const GITHUB_URL = "https://github.com/AlfGoto/Rune";

export function Header({ sha }: { sha: string }) {
  return (
    <header className="flex h-14 items-center justify-between gap-4 border-b px-6 md:px-10">
      <Breadcrumb />
      <div className="flex items-center gap-4 text-xs text-muted-foreground">
        <span className="font-mono">synced from main · {sha}</span>
        <a href={GITHUB_URL} className="hover:text-foreground">
          GitHub
        </a>
      </div>
    </header>
  );
}

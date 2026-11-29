import Link from "next/link";

export default function NotFound() {
  return (
    <>
      <h1 className="text-4xl font-semibold tracking-tight">Page not found</h1>
      <p className="mt-3 text-muted-foreground">This page does not exist (yet).</p>
      <p className="mt-6">
        <Link href="/" className="text-link hover:underline">
          Back to the wiki
        </Link>
      </p>
    </>
  );
}

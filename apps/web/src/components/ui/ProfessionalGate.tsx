import Link from "next/link";

/** Shown where Professional status is needed: what it opens, and how to get it. */
export default function ProfessionalGate({ unlocks }: { unlocks: string }) {
  return (
    <section className="rounded-lg border border-line p-5 text-left">
      <h3 className="text-sm font-semibold">Become a Professional first</h3>
      <p className="mt-1 text-sm text-ink-2">
        Joining Gummi is free, and you can explore everything here. To {unlocks}, pass our three checks
        in your career.
      </p>
      <Link href="/professional" className="btn btn-primary btn-sm mt-4">
        Get evaluated
      </Link>
    </section>
  );
}

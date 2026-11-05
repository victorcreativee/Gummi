import Link from "next/link";
import type { ReactNode } from "react";
import Avatar from "./Avatar";

/** The building blocks every detail page shares: session, project, challenge, opportunity. */

export function DetailCrumb({ href, section, title }: { href: string; section: string; title?: string }) {
  return (
    <span>
      <Link href={href} className="text-ink-3 hover:text-ink">
        {section}
      </Link>
      {title && (
        <>
          <span className="text-ink-3"> / </span>
          {title}
        </>
      )}
    </span>
  );
}

export function DetailMissing({ thing, href, back }: { thing: string; href: string; back: string }) {
  return (
    <section className="mx-auto max-w-md px-4 py-24 text-center">
      <p className="font-serif text-4xl italic">Hmm.</p>
      <h1 className="mt-4 text-xl font-semibold">We couldn&apos;t find that {thing}</h1>
      <p className="mt-2 text-sm text-ink-2">The link may be incomplete.</p>
      <Link href={href} className="btn btn-primary mt-6">
        {back}
      </Link>
    </section>
  );
}

export function DetailTitle({ eyebrow, children }: { eyebrow?: string; children: ReactNode }) {
  return (
    <header className="min-w-0">
      {eyebrow && <p className="eyebrow">{eyebrow}</p>}
      <h1 className="mt-2 font-serif text-4xl leading-tight tracking-tight md:text-5xl">{children}</h1>
    </header>
  );
}

/** Counts stay in the sans face: a serif "1" reads as an "l". */
export function SectionTitle({ children, count }: { children: ReactNode; count?: number }) {
  return (
    <h2 className="font-serif text-2xl tracking-tight">
      {children}
      {count !== undefined && <span className="ml-2 font-sans text-base text-ink-3 tabular-nums">{count}</span>}
    </h2>
  );
}

export function Property({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid grid-cols-[120px_1fr] items-start gap-3 py-1.5 text-sm sm:grid-cols-[160px_1fr] lg:grid-cols-[96px_1fr]">
      <dt className="pt-0.5 text-ink-3">{label}</dt>
      <dd className="min-w-0 text-ink">{children}</dd>
    </div>
  );
}

/** The person behind something, one click from their work. */
export function PersonLink({ id, name, detail }: { id: string; name: string; detail?: string }) {
  return (
    <Link href={`/profile/${id}`} className="group inline-flex max-w-full items-start gap-2">
      <Avatar name={name} size={22} />
      <span className="min-w-0">
        <span className="block group-hover:underline">{name}</span>
        {detail && <span className="block text-xs text-ink-3">{detail}</span>}
      </span>
    </Link>
  );
}

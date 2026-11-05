import type { ReactNode } from "react";

/** What a list shows when there is nothing in it. */
export default function EmptyPanel({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="mt-6 rounded-lg border border-dashed border-line-2 px-6 py-12 text-center">
      <p className="font-serif text-2xl tracking-tight">{title}</p>
      <p className="mt-1 text-sm text-ink-2">{children}</p>
    </div>
  );
}

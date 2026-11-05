import Link from "next/link";

type FilterChipsProps = {
  label: string;
  items: { href: string; label: string; active: boolean }[];
};

/** A row of links that narrow the list below them. */
export default function FilterChips({ label, items }: FilterChipsProps) {
  return (
    <nav className="mt-8 flex flex-wrap gap-1.5" aria-label={label}>
      {items.map((item) => (
        <Link
          key={item.label}
          href={item.href}
          aria-current={item.active ? "page" : undefined}
          className={`rounded-md border px-2.5 py-1 text-sm ${
            item.active ? "border-ink bg-ink text-canvas" : "border-line text-ink-2 hover:bg-paper-2"
          }`}
        >
          {item.label}
        </Link>
      ))}
    </nav>
  );
}

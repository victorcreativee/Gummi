import type { ReactNode } from "react";
import Logo from "../ui/Logo";

type AuthShellProps = {
  title: string;
  subtitle: string;
  children: ReactNode;
  footer: ReactNode;
  quote: string;
};

/** Quiet, centred auth layout with a small human note on wide screens. */
export default function AuthShell({
  title,
  subtitle,
  children,
  footer,
  quote,
}: AuthShellProps) {
  return (
    <main className="grid min-h-screen bg-canvas text-ink lg:grid-cols-[1fr_440px]">
      <section className="flex flex-col px-4 py-6 md:px-8">
        <Logo />

        <div className="mx-auto flex w-full max-w-sm flex-1 flex-col justify-center py-12">
          <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
          <p className="mt-2 text-sm leading-6 text-ink-2">{subtitle}</p>

          <div className="mt-8">{children}</div>

          <p className="mt-8 text-sm text-ink-2">{footer}</p>
        </div>

        <p className="text-center text-xs text-ink-3">
          Proof over noise · GUMMI
        </p>
      </section>

      <aside className="hidden border-l border-line bg-paper p-10 lg:flex lg:flex-col lg:justify-end">
        <p className="font-serif text-[34px] leading-tight text-ink">{quote}</p>
        <div className="mt-8 flex items-center gap-3 text-sm text-ink-2">
          <span className="h-px w-8 bg-line-2" />
          The GUMMI community
        </div>
      </aside>
    </main>
  );
}

import type { ReactNode } from "react";

type PageIntroProps = {
  title: string;
  children: ReactNode;
  /** The page's main button, such as "Host a session". */
  action?: ReactNode;
};

/** The opening of a section page: a plain sentence, what's here, and the main action. */
export default function PageIntro({ title, children, action }: PageIntroProps) {
  return (
    <header className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
      <div className="min-w-0">
        <h1 className="font-serif text-4xl tracking-tight md:text-5xl">{title}</h1>
        <p className="mt-2 max-w-xl text-ink-2">{children}</p>
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </header>
  );
}

import Link from "next/link";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import HostSessionButton from "../../components/learn/HostSessionButton";
import SessionRow from "../../components/learn/SessionRow";
import { getLearningSessions, type LearningSession } from "../../lib/api";
import { CAREER_CATEGORIES, categoryLabel } from "../../lib/format";

type LearnPageProps = {
  searchParams: Promise<{ category?: string }>;
};

export default async function LearnPage({ searchParams }: LearnPageProps) {
  const { category } = await searchParams;
  const selected = CAREER_CATEGORIES.some((c) => c.value === category) ? category : undefined;
  const sessions = await getLearningSessions({ category: selected }).catch((): LearningSession[] => []);
  const upcoming = sessions.filter((s) => !s.past);
  // Most recent first for sessions that have ended.
  const ended = sessions.filter((s) => s.past).reverse();

  const filters = [{ value: undefined, label: "All fields" }, ...CAREER_CATEGORIES];

  return (
    <WorkspaceShell active="learn" title="Learn">
      <main className="mx-auto max-w-4xl px-4 pt-10 pb-24 md:px-8 md:pt-14">
        <header className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h1 className="text-3xl font-semibold tracking-tight">Learn</h1>
            <p className="mt-2 max-w-xl text-sm text-ink-2">
              Live, practical sessions taught by Experts who do the work. Free or $1 to $10, never
              a $300 course. Learn it, then prove it.
            </p>
          </div>
          <HostSessionButton />
        </header>

        <nav className="mt-8 flex flex-wrap gap-1.5" aria-label="Filter by field">
          {filters.map(({ value, label }) => {
            const active = value === selected;
            return (
              <Link
                key={label}
                href={value ? `/learn?category=${value}` : "/learn"}
                aria-current={active ? "page" : undefined}
                className={`rounded-md border px-2.5 py-1 text-sm ${
                  active ? "border-ink bg-ink text-canvas" : "border-line text-ink-2 hover:bg-paper-2"
                }`}
              >
                {label}
              </Link>
            );
          })}
        </nav>

        {upcoming.length > 0 ? (
          <ul className="mt-6 divide-y divide-line rounded-lg border border-line">
            {upcoming.map((session) => (
              <SessionRow key={session.id} session={session} />
            ))}
          </ul>
        ) : (
          <div className="mt-6 rounded-lg border border-dashed border-line-2 px-6 py-12 text-center">
            <p className="font-medium">
              No upcoming sessions{selected ? ` in ${categoryLabel(selected)}` : ""}
            </p>
            <p className="mt-1 text-sm text-ink-2">
              Experts host workshops, critiques and mentorship here.
            </p>
          </div>
        )}

        {ended.length > 0 && (
          <section className="mt-12">
            <h2 className="text-sm font-semibold">Recently ended</h2>
            <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
              {ended.map((session) => (
                <SessionRow key={session.id} session={session} />
              ))}
            </ul>
          </section>
        )}
      </main>
    </WorkspaceShell>
  );
}

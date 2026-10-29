import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import SetChallengeButton from "../../components/challenge/SetChallengeButton";
import ChallengeRow from "../../components/challenge/ChallengeRow";
import { getChallenges, type Challenge } from "../../lib/api";
import { CAREER_CATEGORIES, categoryLabel } from "../../lib/format";

type ChallengesPageProps = {
  searchParams: Promise<{ category?: string }>;
};

export default async function ChallengesPage({ searchParams }: ChallengesPageProps) {
  const { category } = await searchParams;
  const selected = CAREER_CATEGORIES.some((c) => c.value === category) ? category : undefined;
  const challenges = await getChallenges(selected).catch((): Challenge[] => []);
  const open = challenges.filter((c) => c.open);
  const closed = challenges.filter((c) => !c.open);

  const filters = [{ value: undefined, label: "All fields" }, ...CAREER_CATEGORIES];

  return (
    <WorkspaceShell active="challenges" title="Challenges">
      <main className="mx-auto max-w-4xl px-4 pt-10 pb-24 md:px-8 md:pt-14">
        <header className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h1 className="text-3xl font-semibold tracking-tight">Challenges</h1>
            <p className="mt-2 max-w-xl text-sm text-ink-2">
              Real problems set by Experts and Organizations. Take one on, submit your work, and
              it becomes proof that peers and Experts review.
            </p>
          </div>
          <SetChallengeButton />
        </header>

        <nav className="mt-8 flex flex-wrap gap-1.5" aria-label="Filter by field">
          {filters.map(({ value, label }) => {
            const active = value === selected;
            return (
              <a
                key={label}
                href={value ? `/challenges?category=${value}` : "/challenges"}
                aria-current={active ? "page" : undefined}
                className={`rounded-md border px-2.5 py-1 text-sm ${
                  active
                    ? "border-ink bg-ink text-canvas"
                    : "border-line text-ink-2 hover:bg-paper-2"
                }`}
              >
                {label}
              </a>
            );
          })}
        </nav>

        {open.length > 0 ? (
          <ul className="mt-6 divide-y divide-line rounded-lg border border-line">
            {open.map((challenge) => (
              <ChallengeRow key={challenge.id} challenge={challenge} />
            ))}
          </ul>
        ) : (
          <div className="mt-6 rounded-lg border border-dashed border-line-2 px-6 py-12 text-center">
            <p className="font-medium">
              No open challenges{selected ? ` for ${categoryLabel(selected)}` : ""} yet
            </p>
            <p className="mt-1 text-sm text-ink-2">
              Experts and Organizations can set the first one.
            </p>
          </div>
        )}

        {closed.length > 0 && (
          <section className="mt-12">
            <h2 className="text-sm font-semibold">Closed</h2>
            <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
              {closed.map((challenge) => (
                <ChallengeRow key={challenge.id} challenge={challenge} />
              ))}
            </ul>
          </section>
        )}
      </main>
    </WorkspaceShell>
  );
}

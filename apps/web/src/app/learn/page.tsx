import Link from "next/link";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import FilterChips from "../../components/ui/FilterChips";
import EmptyPanel from "../../components/ui/EmptyPanel";
import HostSessionButton from "../../components/learn/HostSessionButton";
import SessionRow from "../../components/learn/SessionRow";
import MySessions from "../../components/learn/MySessions";
import PathsForYou from "../../components/learn/PathsForYou";
import MentoringForYou from "../../components/mentoring/MentoringForYou";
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
      <main className="page">
        <PageIntro title="Learn from people who do the work." action={<HostSessionButton />}>
          Live, practical sessions with Experts and Professionals,{" "}
          <Link href="/learn/paths" className="link">
            paths
          </Link>{" "}
          that lay out a field step by step, and{" "}
          <Link href="/learn/mentors" className="link">
            mentors
          </Link>{" "}
          who take a few people at a time. Free or $1 to $10, never a $300 course. Learn it, then prove it.
        </PageIntro>

        <MentoringForYou />

        <PathsForYou />

        <MySessions />

        <FilterChips
          label="Filter by field"
          items={filters.map(({ value, label }) => ({
            label,
            href: value ? `/learn?category=${value}` : "/learn",
            active: value === selected,
          }))}
        />

        {upcoming.length > 0 ? (
          <ul className="card-list mt-6">
            {upcoming.map((session) => (
              <SessionRow key={session.id} session={session} />
            ))}
          </ul>
        ) : (
          <EmptyPanel title={`No upcoming sessions${selected ? ` in ${categoryLabel(selected)}` : ""}`}>
            Experts and Professionals host workshops, critiques and mentorship here.
          </EmptyPanel>
        )}

        {ended.length > 0 && (
          <section className="mt-12">
            <h2 className="text-sm font-semibold">Recently ended</h2>
            <ul className="card-list mt-3">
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

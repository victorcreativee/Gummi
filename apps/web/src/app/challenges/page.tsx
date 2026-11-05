import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import FilterChips from "../../components/ui/FilterChips";
import EmptyPanel from "../../components/ui/EmptyPanel";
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
      <main className="page">
        <PageIntro title="Take on a real problem." action={<SetChallengeButton />}>
          Set by Experts and Organizations. Submit your work and it becomes proof that peers and
          Experts review.
        </PageIntro>

        <FilterChips
          label="Filter by field"
          items={filters.map(({ value, label }) => ({
            label,
            href: value ? `/challenges?category=${value}` : "/challenges",
            active: value === selected,
          }))}
        />

        {open.length > 0 ? (
          <ul className="card-list mt-6">
            {open.map((challenge) => (
              <ChallengeRow key={challenge.id} challenge={challenge} />
            ))}
          </ul>
        ) : (
          <EmptyPanel title={`No open challenges${selected ? ` for ${categoryLabel(selected)}` : ""} yet`}>
            Experts and Organizations can set the first one.
          </EmptyPanel>
        )}

        {closed.length > 0 && (
          <section className="mt-12">
            <h2 className="text-sm font-semibold">Closed</h2>
            <ul className="card-list mt-3">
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

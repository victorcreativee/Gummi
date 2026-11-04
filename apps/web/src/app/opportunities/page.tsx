import Link from "next/link";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PostOpportunityButton from "../../components/opportunity/PostOpportunityButton";
import OpportunityRow from "../../components/opportunity/OpportunityRow";
import MyApplications from "../../components/opportunity/MyApplications";
import MyPostings from "../../components/opportunity/MyPostings";
import { getOpportunities, type Opportunity } from "../../lib/api";
import { OPPORTUNITY_TYPES } from "../../lib/format";

type OpportunitiesPageProps = {
  searchParams: Promise<{ type?: string }>;
};

export default async function OpportunitiesPage({ searchParams }: OpportunitiesPageProps) {
  const { type } = await searchParams;
  const selected = OPPORTUNITY_TYPES.some((t) => t.value === type) ? type : undefined;
  const opportunities = await getOpportunities({ type: selected }).catch((): Opportunity[] => []);

  const filters = [{ value: undefined, label: "All" }, ...OPPORTUNITY_TYPES];

  return (
    <WorkspaceShell active="opportunities" title="Opportunities">
      <main className="page">
        <header className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h1 className="text-3xl font-semibold tracking-tight">Opportunities</h1>
            <p className="mt-2 max-w-xl text-sm text-ink-2">
              Work, seats and funding that open up through trust, not connections. Each one says
              what unlocks it: verified proof and how well you work with a team.
            </p>
          </div>
          <PostOpportunityButton />
        </header>

        <MyPostings />
        <MyApplications />

        <nav className="mt-8 flex flex-wrap gap-1.5" aria-label="Filter by type">
          {filters.map(({ value, label }) => {
            const active = value === selected;
            return (
              <Link
                key={label}
                href={value ? `/opportunities?type=${value}` : "/opportunities"}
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

        {opportunities.length > 0 ? (
          <ul className="card-list mt-6">
            {opportunities.map((opportunity) => (
              <OpportunityRow key={opportunity.id} opportunity={opportunity} />
            ))}
          </ul>
        ) : (
          <div className="mt-6 rounded-lg border border-dashed border-line-2 px-6 py-12 text-center">
            <p className="font-medium">No open opportunities{selected ? " of this type" : ""} yet</p>
            <p className="mt-1 text-sm text-ink-2">
              Organizations, Partners and Experts post them here.
            </p>
          </div>
        )}
      </main>
    </WorkspaceShell>
  );
}

import Link from "next/link";
import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import FilterChips from "../../components/ui/FilterChips";
import EmptyPanel from "../../components/ui/EmptyPanel";
import PostOpportunityButton from "../../components/opportunity/PostOpportunityButton";
import OpportunityRow from "../../components/opportunity/OpportunityRow";
import MyApplications from "../../components/opportunity/MyApplications";
import MyPostings from "../../components/opportunity/MyPostings";
import AlertFields from "../../components/opportunity/AlertFields";
import { getOpportunities, type Opportunity } from "../../lib/api";
import { OPPORTUNITY_TYPES } from "../../lib/format";

type OpportunitiesPageProps = {
  searchParams: Promise<{ type?: string }>;
};

export default async function OpportunitiesPage({
  searchParams,
}: OpportunitiesPageProps) {
  const { type } = await searchParams;
  const selected = OPPORTUNITY_TYPES.some((t) => t.value === type)
    ? type
    : undefined;
  const opportunities = await getOpportunities({ type: selected }).catch(
    (): Opportunity[] => [],
  );

  const filters = [{ value: undefined, label: "All" }, ...OPPORTUNITY_TYPES];

  return (
    <WorkspaceShell active="opportunities" title="Opportunities">
      <main className="page">
        <PageIntro
          title="Opened by trust, not connections."
          action={<PostOpportunityButton />}
        >
          Work, seats and funding. Each one says what unlocks it: verified proof
          and how well you work with a team. Teams building something of their
          own are in{" "}
          <Link href="/ventures" className="link">
            Ventures
          </Link>
          . Hiring?{" "}
          <Link href="/talent" className="link">
            Find people by what they&apos;ve proven
          </Link>{" "}
          and keep track of every role on your{" "}
          <Link href="/hiring" className="link">
            hiring desk
          </Link>
          .
        </PageIntro>

        <MyPostings />
        <MyApplications />
        <AlertFields />

        <FilterChips
          label="Filter by type"
          items={filters.map(({ value, label }) => ({
            label,
            href: value ? `/opportunities?type=${value}` : "/opportunities",
            active: value === selected,
          }))}
        />

        {opportunities.length > 0 ? (
          <ul className="card-list mt-6">
            {opportunities.map((opportunity) => (
              <OpportunityRow key={opportunity.id} opportunity={opportunity} />
            ))}
          </ul>
        ) : (
          <EmptyPanel
            title={`No open opportunities${selected ? " of this type" : ""} yet`}
          >
            Organizations, Partners and Experts post them here.
          </EmptyPanel>
        )}
      </main>
    </WorkspaceShell>
  );
}

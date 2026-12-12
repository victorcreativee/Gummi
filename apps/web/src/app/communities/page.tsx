import WorkspaceShell from "../../components/workspace/WorkspaceShell";
import PageIntro from "../../components/ui/PageIntro";
import FilterChips from "../../components/ui/FilterChips";
import EmptyPanel from "../../components/ui/EmptyPanel";
import CommunityRow from "../../components/community/CommunityRow";
import { MyCommunities, StartCommunityButton } from "../../components/community/CommunityExtras";
import { communities, type Community } from "../../lib/api";
import { CAREER_CATEGORIES, categoryLabel } from "../../lib/format";

type CommunitiesPageProps = {
  searchParams: Promise<{ career?: string }>;
};

export default async function CommunitiesPage({ searchParams }: CommunitiesPageProps) {
  const { career } = await searchParams;
  const selected = CAREER_CATEGORIES.some((c) => c.value === career) ? career : undefined;
  const found = await communities.list(selected).catch((): Community[] => []);
  const filters = [{ value: undefined, label: "All careers" }, ...CAREER_CATEGORIES];

  return (
    <WorkspaceShell active="communities" title="Communities">
      <main className="page">
        <PageIntro title="Find your people." action={<StartCommunityButton />}>
          Groups by career, city or shared goal. Share work in progress, ask questions, and hear about work before
          it&apos;s posted anywhere else.
        </PageIntro>

        <MyCommunities />

        <FilterChips
          label="Filter by career"
          items={filters.map(({ value, label }) => ({
            label,
            href: value ? `/communities?career=${value}` : "/communities",
            active: value === selected,
          }))}
        />

        {found.length > 0 ? (
          <ul className="card-list mt-6">
            {found.map((community) => (
              <CommunityRow key={community.id} community={community} />
            ))}
          </ul>
        ) : (
          <EmptyPanel title={`No communities${selected ? ` for ${categoryLabel(selected)}` : ""} yet`}>
            Professionals, Experts and Organizations can start the first one.
          </EmptyPanel>
        )}
      </main>
    </WorkspaceShell>
  );
}

import Link from "next/link";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import PageIntro from "../../../components/ui/PageIntro";
import FilterChips from "../../../components/ui/FilterChips";
import EmptyPanel from "../../../components/ui/EmptyPanel";
import MakePathButton from "../../../components/learn/MakePathButton";
import { getPaths, type LearningPath } from "../../../lib/api";
import { CAREER_CATEGORIES, categoryLabel } from "../../../lib/format";

export default async function PathsPage({ searchParams }: { searchParams: Promise<{ career?: string }> }) {
  const { career } = await searchParams;
  const selected = CAREER_CATEGORIES.some((c) => c.value === career) ? career : undefined;
  const found = await getPaths(selected).catch((): LearningPath[] => []);
  const filters = [{ value: undefined, label: "All fields" }, ...CAREER_CATEGORIES];
  const crumb = (
    <span>
      <Link href="/learn" className="text-ink-3 hover:text-ink">
        Learn
      </Link>
      <span className="text-ink-3"> / </span>Paths
    </span>
  );

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="page">
        <PageIntro title="Paths through a field, laid out by Experts." action={<MakePathButton />}>
          Each path is the route an Expert would give someone starting out: challenges to enter, sessions to attend,
          work to build, and Gummi&apos;s checks at the end. Your progress comes from what you actually do.
        </PageIntro>

        <FilterChips
          label="Filter by field"
          items={filters.map(({ value, label }) => ({
            label,
            href: value ? `/learn/paths?career=${value}` : "/learn/paths",
            active: value === selected,
          }))}
        />

        {found.length > 0 ? (
          <ul className="card-list mt-6">
            {found.map((path) => (
              <li key={path.id}>
                <Link href={`/learn/paths/${path.id}`} className="flex h-full flex-col px-4 py-4 hover:bg-paper">
                  <p className="text-xs text-ink-3">{categoryLabel(path.career)}</p>
                  <p className="mt-1 font-medium">{path.title}</p>
                  <p className="mt-1 line-clamp-2 text-sm text-ink-2">{path.summary}</p>
                  <div className="mt-auto flex flex-wrap justify-between gap-x-4 gap-y-1 pt-3 text-xs text-ink-3">
                    <span className="tabular-nums">
                      {path.stepCount} steps · {path.followerCount === 1 ? "1 follower" : `${path.followerCount} followers`}
                    </span>
                    <span>By {path.creatorName || "Gummi Expert"}</span>
                  </div>
                </Link>
              </li>
            ))}
          </ul>
        ) : (
          <EmptyPanel title={`No paths${selected ? ` in ${categoryLabel(selected)}` : ""} yet`}>
            Experts lay out paths through their field. The first ones are on their way.
          </EmptyPanel>
        )}
      </main>
    </WorkspaceShell>
  );
}

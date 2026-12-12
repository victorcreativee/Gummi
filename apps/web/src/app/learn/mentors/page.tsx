import Link from "next/link";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import PageIntro from "../../../components/ui/PageIntro";
import FilterChips from "../../../components/ui/FilterChips";
import EmptyPanel from "../../../components/ui/EmptyPanel";
import Avatar from "../../../components/ui/Avatar";
import MentoringLink from "../../../components/mentoring/MentoringLink";
import { getMentors, type MentorCard } from "../../../lib/api";
import { CAREER_CATEGORIES, categoryLabel, mentorRecord, mentorTitle } from "../../../lib/format";

export default async function MentorsPage({ searchParams }: { searchParams: Promise<{ career?: string }> }) {
  const { career } = await searchParams;
  const selected = CAREER_CATEGORIES.some((c) => c.value === career) ? career : undefined;
  const found = await getMentors(selected).catch((): MentorCard[] => []);
  const filters = [{ value: undefined, label: "All fields" }, ...CAREER_CATEGORIES];
  const crumb = (
    <span>
      <Link href="/learn" className="text-ink-3 hover:text-ink">
        Learn
      </Link>
      <span className="text-ink-3"> / </span>Mentors
    </span>
  );

  return (
    <WorkspaceShell active="learn" title={crumb}>
      <main className="page">
        <PageIntro title="Someone a few steps ahead, in your corner." action={<MentoringLink />}>
          Experts, and Professionals who have passed Gummi&apos;s checks, each take a few new members at a time. Tell
          one what you&apos;re working towards. If they say yes, you meet, keep notes together, and get honest feedback
          on your work. It&apos;s free.
        </PageIntro>

        <FilterChips
          label="Filter by field"
          items={filters.map(({ value, label }) => ({
            label,
            href: value ? `/learn/mentors?career=${value}` : "/learn/mentors",
            active: value === selected,
          }))}
        />

        {found.length > 0 ? (
          <ul className="card-list mt-6">
            {found.map(({ offer, spotsLeft, mentored, helped }) => (
              <li key={offer.id}>
                <Link href={`/learn/mentors/${offer.id}`} className="flex h-full flex-col px-4 py-4 hover:bg-paper">
                  <div className="flex items-center gap-3">
                    <Avatar name={offer.mentorName || undefined} size={32} />
                    <div className="min-w-0">
                      <p className="truncate font-medium">{offer.mentorName || "Gummi mentor"}</p>
                      <p className="truncate text-xs text-ink-3">
                        {mentorTitle(offer.mentorRole)} · {categoryLabel(offer.career)}
                      </p>
                    </div>
                  </div>
                  <p className="mt-3 line-clamp-3 text-sm text-ink-2">{offer.about}</p>
                  <div className="mt-auto flex flex-wrap justify-between gap-x-4 gap-y-1 pt-3 text-xs text-ink-3">
                    <span className={spotsLeft > 0 ? "text-ok" : undefined}>
                      {spotsLeft > 0 ? (spotsLeft === 1 ? "1 spot open" : `${spotsLeft} spots open`) : "Full right now"}
                    </span>
                    <span className="tabular-nums">{mentorRecord(mentored, helped)}</span>
                  </div>
                </Link>
              </li>
            ))}
          </ul>
        ) : (
          <EmptyPanel title={`No mentors${selected ? ` in ${categoryLabel(selected)}` : ""} yet`}>
            Experts and Professionals offer to mentor from their mentoring page. The first ones are on their way.
          </EmptyPanel>
        )}
      </main>
    </WorkspaceShell>
  );
}

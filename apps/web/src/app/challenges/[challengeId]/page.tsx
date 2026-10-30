import Link from "next/link";
import type { ReactNode } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import SubmitWorkPanel from "../../../components/challenge/SubmitWorkPanel";
import Badge from "../../../components/ui/Badge";
import Avatar from "../../../components/ui/Avatar";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import {
  getChallenge,
  getChallengeSubmissions,
  type ChallengeSubmission,
} from "../../../lib/api";
import { categoryLabel, formatDate, formatDay, humanize, statusTone } from "../../../lib/format";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";

type ChallengePageProps = {
  params: Promise<{ challengeId: string }>;
};

function Property({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid grid-cols-[120px_1fr] items-start gap-3 py-1.5 text-sm sm:grid-cols-[160px_1fr] lg:grid-cols-[96px_1fr]">
      <dt className="pt-0.5 text-ink-3">{label}</dt>
      <dd className="min-w-0 text-ink">{children}</dd>
    </div>
  );
}

function SubmissionRow({ submission, rank }: { submission: ChallengeSubmission; rank: number }) {
  const reviewed = (submission.reviewCount || 0) > 0;
  return (
    <li>
      <a href={`/proofs/${submission.id}`} className="flex items-center gap-4 px-4 py-3 hover:bg-paper">
        <span className="w-5 shrink-0 text-right text-sm text-ink-3 tabular-nums">{rank}</span>
        <Avatar name={submission.ownerName || undefined} size={28} />
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-medium">{submission.title}</p>
          <p className="mt-0.5 text-xs text-ink-3">
            {submission.ownerName || "GUMMI member"} · {formatDate(submission.createdAt)}
          </p>
        </div>
        <div className="shrink-0 text-right">
          {reviewed ? (
            <>
              <p className="text-sm font-medium tabular-nums">{submission.verificationScore}</p>
              <p className="text-xs text-ink-3">
                {submission.reviewCount} {submission.reviewCount === 1 ? "review" : "reviews"}
              </p>
            </>
          ) : (
            <span className="text-xs text-ink-3">Awaiting review</span>
          )}
        </div>
        {submission.reviewStatus === "VERIFIED" && (
          <Badge tone={statusTone(submission.reviewStatus)}>Verified</Badge>
        )}
      </a>
    </li>
  );
}

export default async function ChallengePage({ params }: ChallengePageProps) {
  const { challengeId } = await params;
  const [challenge, submissions] = await Promise.all([
    getChallenge(challengeId).catch(() => null),
    getChallengeSubmissions(challengeId).catch((): ChallengeSubmission[] => []),
  ]);

  const crumb = (
    <span>
      <Link href="/challenges" className="text-ink-3 hover:text-ink">
        Challenges
      </Link>
      {challenge && (
        <>
          <span className="text-ink-3"> / </span>
          {challenge.title}
        </>
      )}
    </span>
  );

  if (!challenge) {
    return (
      <WorkspaceShell active="challenges" title={crumb}>
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <p className="font-serif text-4xl italic">Hmm.</p>
          <h1 className="mt-4 text-xl font-semibold">We couldn&apos;t find that challenge</h1>
          <p className="mt-2 text-sm text-ink-2">The link may be incomplete.</p>
          <Link href="/challenges" className="btn btn-primary mt-6">
            All challenges
          </Link>
        </section>
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="challenges" title={crumb}>
      <article className="page-detail">
        <Link href="/challenges" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> All challenges
        </Link>

        <div className="detail-grid mt-10">
          <header className="min-w-0">
            <p className="eyebrow">
              {categoryLabel(challenge.careerCategory)} / {humanize(challenge.level)}
            </p>
            <h1 className="mt-2 text-4xl leading-tight font-semibold tracking-tight md:text-[44px]">
              {challenge.title}
            </h1>
          </header>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                <Property label="Status">
                  {challenge.open ? <Badge tone="ok" dot>Open</Badge> : <Badge>Closed</Badge>}
                </Property>
                <Property label="Deadline">
                  {challenge.deadline ? formatDay(challenge.deadline) : "None"}
                </Property>
                <Property label="Set by">
                  {challenge.creatorName}
                  <span className="text-ink-3">
                    {" "}· {ROLE_LABELS[normalizeRole(challenge.creatorRole)]}
                  </span>
                </Property>
                <Property label="Posted">{formatDate(challenge.createdAt)}</Property>
              </dl>
            </div>
          </aside>

          <div className="min-w-0">
            <section className="mt-10">
              <h2 className="text-lg font-semibold tracking-tight">The brief</h2>
              <p className="mt-3 text-[15px] leading-7 whitespace-pre-line text-ink-2">
                {challenge.brief}
              </p>
            </section>

            <section className="mt-10">
              <h2 className="text-lg font-semibold tracking-tight">What to submit</h2>
              <p className="mt-3 text-[15px] leading-7 whitespace-pre-line text-ink-2">
                {challenge.deliverables}
              </p>
            </section>

            <section id="submissions" className="mt-16 scroll-mt-20 border-t border-line pt-10">
              <h2 className="text-lg font-semibold tracking-tight">
                Submissions <span className="font-normal text-ink-3">{submissions.length}</span>
              </h2>
              <p className="mt-1 text-sm text-ink-2">
                Ranked by verification score from peer and Expert reviews. Open one to review it.
              </p>

              {submissions.length > 0 ? (
                <ol className="mt-4 divide-y divide-line rounded-lg border border-line">
                  {submissions.map((submission, index) => (
                    <SubmissionRow key={submission.id} submission={submission} rank={index + 1} />
                  ))}
                </ol>
              ) : (
                <p className="mt-6 text-sm text-ink-3">No submissions yet. Be the first.</p>
              )}

              <div className="mt-6">
                <SubmitWorkPanel
                  challengeId={challenge.id}
                  careerCategory={challenge.careerCategory}
                  creatorId={challenge.creatorId}
                  open={challenge.open}
                  submitterIds={submissions.map((s) => s.userId)}
                />
              </div>
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}

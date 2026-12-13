import Link from "next/link";
import SaveButton from "../../../components/ui/SaveButton";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import {
  DetailCrumb,
  DetailMissing,
  DetailTitle,
  PersonLink,
  Property,
  SectionTitle,
} from "../../../components/ui/Detail";
import JumpAction from "../../../components/ui/JumpAction";
import LevelMark from "../../../components/challenge/LevelMark";
import SubmitWorkPanel from "../../../components/challenge/SubmitWorkPanel";
import Badge from "../../../components/ui/Badge";
import Avatar from "../../../components/ui/Avatar";
import { ArrowLeftIcon } from "../../../components/ui/Icons";
import {
  getChallenge,
  getChallengeSubmissions,
  type ChallengeSubmission,
} from "../../../lib/api";
import {
  categoryLabel,
  deadlineText,
  formatDate,
  statusTone,
} from "../../../lib/format";
import { ROLE_LABELS, normalizeRole } from "../../../lib/roles";

type ChallengePageProps = {
  params: Promise<{ challengeId: string }>;
};

function SubmissionRow({
  submission,
  rank,
}: {
  submission: ChallengeSubmission;
  rank: number;
}) {
  const reviewed = (submission.reviewCount || 0) > 0;
  return (
    <li>
      <a
        href={`/proofs/${submission.id}`}
        className="flex items-center gap-4 px-4 py-3 hover:bg-paper"
      >
        <span className="w-5 shrink-0 text-right text-sm text-ink-3 tabular-nums">
          {rank}
        </span>
        <Avatar name={submission.ownerName || undefined} size={28} />
        <div className="min-w-0 flex-1">
          <p className="truncate text-sm font-medium">{submission.title}</p>
          <p className="mt-0.5 text-xs text-ink-3">
            {submission.ownerName || "Gummi member"} ·{" "}
            {formatDate(submission.createdAt)}
          </p>
        </div>
        <div className="shrink-0 text-right">
          {reviewed ? (
            <>
              <p className="text-sm font-medium tabular-nums">
                {submission.verificationScore}
              </p>
              <p className="text-xs text-ink-3">
                {submission.reviewCount}{" "}
                {submission.reviewCount === 1 ? "review" : "reviews"}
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
    <DetailCrumb
      href="/challenges"
      section="Challenges"
      title={challenge?.title}
    />
  );

  if (!challenge) {
    return (
      <WorkspaceShell active="challenges" title={crumb}>
        <DetailMissing
          thing="challenge"
          href="/challenges"
          back="All challenges"
        />
      </WorkspaceShell>
    );
  }

  return (
    <WorkspaceShell active="challenges" title={crumb}>
      <article className="page-detail">
        <div className="flex items-center justify-between gap-3">
          <Link href="/challenges" className="btn btn-ghost btn-sm -ml-2.5">
            <ArrowLeftIcon size={14} /> All challenges
          </Link>
          <SaveButton
            kind="CHALLENGE"
            targetId={challenge.id}
            title={challenge.title}
          />
        </div>

        <div className="detail-grid mt-10">
          <DetailTitle eyebrow={categoryLabel(challenge.careerCategory)}>
            {challenge.title}
          </DetailTitle>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                <Property label="Status">
                  {challenge.open ? (
                    <Badge tone="ok" dot>
                      Open
                    </Badge>
                  ) : (
                    <Badge>Closed</Badge>
                  )}
                </Property>
                <Property label="Level">
                  <LevelMark level={challenge.level} />
                </Property>
                <Property label="Deadline">{deadlineText(challenge)}</Property>
                <Property label="Set by">
                  <PersonLink
                    id={challenge.creatorId}
                    name={challenge.creatorName}
                    detail={ROLE_LABELS[normalizeRole(challenge.creatorRole)]}
                  />
                </Property>
                <Property label="Posted">
                  {formatDate(challenge.createdAt)}
                </Property>
              </dl>
              {challenge.open && (
                <JumpAction
                  label="Take this on"
                  target="submit"
                  loginLabel="Log in to take this on"
                  excludeIds={[
                    challenge.creatorId,
                    ...submissions.map((s) => s.userId),
                  ]}
                />
              )}
            </div>
          </aside>

          <div className="min-w-0">
            <section className="mt-8">
              <SectionTitle>The brief</SectionTitle>
              <p className="mt-3 text-[17px] leading-8 whitespace-pre-line text-ink">
                {challenge.brief}
              </p>
            </section>

            <section className="mt-10">
              <SectionTitle>What to submit</SectionTitle>
              <p className="mt-3 text-[17px] leading-8 whitespace-pre-line text-ink">
                {challenge.deliverables}
              </p>
            </section>

            <section
              id="submissions"
              className="mt-16 scroll-mt-20 border-t border-line pt-10"
            >
              <SectionTitle count={submissions.length}>
                Submissions
              </SectionTitle>
              <p className="mt-1 text-sm text-ink-2">
                Ranked by verification score from peer and Expert reviews. Open
                one to review it.
              </p>

              {submissions.length > 0 ? (
                <ol className="mt-4 divide-y divide-line rounded-lg border border-line">
                  {submissions.map((submission, index) => (
                    <SubmissionRow
                      key={submission.id}
                      submission={submission}
                      rank={index + 1}
                    />
                  ))}
                </ol>
              ) : (
                <p className="mt-6 text-sm text-ink-3">
                  No submissions yet. Be the first.
                </p>
              )}

              <div id="submit" className="mt-6 scroll-mt-20">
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

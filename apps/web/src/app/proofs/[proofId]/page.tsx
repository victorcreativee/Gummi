import Link from "next/link";
import SaveButton from "../../../components/ui/SaveButton";
import type { ReactNode } from "react";
import WorkspaceShell from "../../../components/workspace/WorkspaceShell";
import { BackToOwner } from "../../../components/profile/ViewerLinks";
import Badge from "../../../components/ui/Badge";
import Avatar from "../../../components/ui/Avatar";
import ReviewPanel from "../../../components/proof/ReviewPanel";
import FirstReadPanel from "../../../components/proof/FirstReadPanel";
import OwnerActions from "../../../components/proof/OwnerActions";
import DuplicateNotice from "../../../components/proof/DuplicateNotice";
import ReportButton from "../../../components/ui/ReportButton";
import { ExternalIcon } from "../../../components/ui/Icons";
import {
  getChallenge,
  getPerson,
  getProofById,
  getProofReviews,
  type ProofReview,
} from "../../../lib/api";
import {
  categoryLabel,
  formatDate,
  humanize,
  proofStatus,
  safeLink,
} from "../../../lib/format";
import ViewBeacon from "../../../components/reach/ViewBeacon";

type ProofDetailPageProps = {
  params: Promise<{
    proofId: string;
  }>;
};

function Property({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid grid-cols-[120px_1fr] items-start gap-3 py-1.5 text-sm sm:grid-cols-[160px_1fr] lg:grid-cols-[96px_1fr]">
      <dt className="pt-0.5 text-ink-3">{label}</dt>
      <dd className="min-w-0 text-ink">{children}</dd>
    </div>
  );
}

function Section({ title, body }: { title: string; body?: string }) {
  if (!body) return null;
  return (
    <section className="mt-10">
      <h2 className="text-lg font-semibold tracking-tight">{title}</h2>
      <p className="mt-3 text-[15px] leading-7 whitespace-pre-line text-ink-2">
        {body}
      </p>
    </section>
  );
}

function ReviewItem({ review }: { review: ProofReview }) {
  const mean = (review.quality + review.execution + review.originality) / 3;
  return (
    <li className="py-5">
      <div className="flex items-start gap-3">
        <Avatar name={review.reviewerName} size={28} />
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
            <p className="text-sm font-medium">{review.reviewerName}</p>
            {review.reviewerRole === "EXPERT" ? (
              <Badge tone="brand">Expert</Badge>
            ) : (
              <span className="text-xs text-ink-3">Peer</span>
            )}
            <span className="text-xs text-ink-3">
              · {formatDate(review.createdAt)}
            </span>
          </div>
          <p className="mt-1 text-xs text-ink-3 tabular-nums">
            {mean.toFixed(1)} / 5 · quality {review.quality} · execution{" "}
            {review.execution} · originality {review.originality}
          </p>
          <p className="mt-3 text-sm leading-6 whitespace-pre-line text-ink">
            {review.strengths}
          </p>
          {review.suggestions && (
            <p className="mt-3 border-l-2 border-line-2 pl-3 text-sm leading-6 whitespace-pre-line text-ink-2">
              {review.suggestions}
            </p>
          )}
        </div>
      </div>
    </li>
  );
}

export default async function ProofDetailPage({
  params,
}: ProofDetailPageProps) {
  const { proofId } = await params;
  const [proof, reviews] = await Promise.all([
    getProofById(proofId).catch(() => null),
    getProofReviews(proofId).catch((): ProofReview[] => []),
  ]);

  if (!proof) {
    return (
      <WorkspaceShell active="journey" title="Proof">
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <p className="font-serif text-4xl italic">Hmm.</p>
          <h1 className="mt-4 text-xl font-semibold">
            We couldn&apos;t find that proof
          </h1>
          <p className="mt-2 text-sm text-ink-2">
            It may have been removed, or the link is incomplete.
          </p>
          <Link href="/dashboard" className="btn btn-primary mt-6">
            Go to My Journey
          </Link>
        </section>
      </WorkspaceShell>
    );
  }

  const [challenge, owner] = await Promise.all([
    proof.challengeId
      ? getChallenge(proof.challengeId).catch(() => null)
      : null,
    // Older proofs didn't store a name; the directory has it.
    proof.ownerName ? null : getPerson(proof.userId).catch(() => null),
  ]);
  const ownerName = proof.ownerName || owner?.fullName;
  const status = proofStatus(proof);
  const link = safeLink(proof.proofLink);
  const tools: string[] = (proof.toolsUsed || "")
    .split(",")
    .map((t: string) => t.trim())
    .filter(Boolean);

  return (
    <WorkspaceShell active="journey" title={proof.title}>
      <article className="page-detail">
        <div className="flex items-center justify-between gap-3">
          <BackToOwner ownerId={proof.userId} ownerName={ownerName} />
          <SaveButton kind="PROOF" targetId={proof.id} title={proof.title} />
        </div>
        <ViewBeacon kind="PROOF" objectId={proof.id} ownerId={proof.userId} />

        <div className="detail-grid mt-10">
          <header className="min-w-0">
            <p className="eyebrow">
              {categoryLabel(proof.careerCategory)} /{" "}
              {humanize(proof.proofType)}
            </p>
            <h1 className="mt-2 text-4xl leading-tight font-semibold tracking-tight md:text-[44px]">
              {proof.title}
            </h1>

            {/* Notion-style properties */}
            <OwnerActions
              proofId={proof.id}
              ownerId={proof.userId}
              reviewCount={reviews.length}
              isChallengeAnswer={Boolean(proof.challengeId)}
              current={{
                title: proof.title,
                careerCategory: proof.careerCategory,
                proofType: proof.proofType,
                description: proof.description,
                challenge: proof.challenge,
                process: proof.process,
                outcome: proof.outcome,
                proofLink: proof.proofLink,
                toolsUsed: proof.toolsUsed,
              }}
            />
          </header>

          <aside className="detail-side">
            <div className="lg:sticky lg:top-20">
              <dl className="border-y border-line py-3">
                {ownerName && (
                  <Property label="By">
                    <Link
                      href={`/profile/${proof.userId}`}
                      className="hover:underline"
                    >
                      {ownerName}
                    </Link>
                  </Property>
                )}
                {challenge && (
                  <Property label="Challenge">
                    <Link
                      href={`/challenges/${challenge.id}#submissions`}
                      className="link"
                    >
                      {challenge.title}
                    </Link>
                  </Property>
                )}
                <Property label="Status">
                  <Badge tone={status.tone} dot>
                    {status.label}
                  </Badge>
                </Property>
                {reviews.length > 0 && (
                  <Property label="Verification">
                    <span className="tabular-nums">
                      {proof.verificationScore} / 100
                    </span>
                    <span className="text-ink-3">
                      {" "}
                      · {reviews.length}{" "}
                      {reviews.length === 1 ? "review" : "reviews"}
                    </span>
                  </Property>
                )}
                {proof.createdAt && (
                  <Property label="Submitted">
                    {formatDate(proof.createdAt)}
                  </Property>
                )}
                {tools.length > 0 && (
                  <Property label="Tools">
                    <span className="flex flex-wrap gap-1.5">
                      {tools.map((tool) => (
                        <span
                          key={tool}
                          className="rounded-md bg-paper-2 px-1.5 py-0.5 font-mono text-xs text-ink-2"
                        >
                          {tool}
                        </span>
                      ))}
                    </span>
                  </Property>
                )}
                {link && (
                  <Property label="Link">
                    <a
                      href={link}
                      target="_blank"
                      rel="noreferrer"
                      className="link inline-flex max-w-full items-center gap-1 break-all"
                    >
                      {link.replace(/^https?:\/\//, "")}
                      <ExternalIcon size={13} className="shrink-0" />
                    </a>
                  </Property>
                )}
              </dl>
              <div className="mt-3">
                <ReportButton
                  targetType="PROOF"
                  targetId={proof.id}
                  targetOwnerId={proof.userId}
                  targetTitle={proof.title}
                />
              </div>
            </div>
          </aside>

          <div className="min-w-0">
            {proof.duplicateOfProofId && (
              <DuplicateNotice
                proofId={proof.id}
                ownerId={proof.userId}
                ownerName={proof.ownerName}
                originalId={proof.duplicateOfProofId}
                reason={proof.duplicateReason}
                note={proof.duplicateNote}
              />
            )}

            {proof.reviewNotes && (
              <aside className="mt-8 flex gap-3 rounded-lg bg-paper p-4">
                <div>
                  <p className="text-sm font-medium">Reviewer note</p>
                  <p className="mt-1 text-sm leading-6 text-ink-2">
                    {proof.reviewNotes}
                  </p>
                </div>
              </aside>
            )}

            <p className="mt-10 text-[17px] leading-8 whitespace-pre-line text-ink">
              {proof.description}
            </p>

            <Section title="The challenge" body={proof.challenge} />
            <Section title="The process" body={proof.process} />
            <Section title="The outcome" body={proof.outcome} />

            {link && (
              <div className="mt-12 border-t border-line pt-8">
                <a
                  href={link}
                  target="_blank"
                  rel="noreferrer"
                  className="btn btn-primary"
                >
                  Open the original work <ExternalIcon size={14} />
                </a>
              </div>
            )}

            <section
              id="feedback"
              className="mt-16 scroll-mt-20 border-t border-line pt-10"
            >
              <h2 className="text-lg font-semibold tracking-tight">Feedback</h2>
              <p className="mt-1 text-sm text-ink-2">
                Verified after one Expert review, or three peer reviews,
                averaging 3.5 or more.
              </p>

              <div className="mt-6">
                <FirstReadPanel proofId={proof.id} />
              </div>

              {reviews.length > 0 ? (
                <ul className="mt-4 divide-y divide-line">
                  {reviews.map((review) => (
                    <ReviewItem key={review.id} review={review} />
                  ))}
                </ul>
              ) : (
                <p className="mt-6 text-sm text-ink-3">
                  Nobody&apos;s reviewed this yet.
                </p>
              )}

              <div className="mt-6">
                <ReviewPanel
                  proofId={proof.id}
                  ownerId={proof.userId}
                  reviewerIds={reviews.map((r) => r.reviewerId)}
                />
              </div>
            </section>
          </div>
        </div>
      </article>
    </WorkspaceShell>
  );
}

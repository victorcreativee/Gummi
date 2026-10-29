import Link from "next/link";
import type { ReactNode } from "react";
import WorkspaceTopbar from "../../../components/workspace/WorkspaceTopbar";
import Badge from "../../../components/ui/Badge";
import Avatar from "../../../components/ui/Avatar";
import ReviewPanel from "../../../components/proof/ReviewPanel";
import FirstReadPanel from "../../../components/proof/FirstReadPanel";
import {
  ArrowLeftIcon,
  ExternalIcon,
  SparkIcon,
} from "../../../components/ui/Icons";
import { getChallenge, getProofById, getProofReviews, type ProofReview } from "../../../lib/api";
import { formatDate, humanize, statusTone } from "../../../lib/format";

type ProofDetailPageProps = {
  params: Promise<{
    proofId: string;
  }>;
};

function Property({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="grid grid-cols-[120px_1fr] items-start gap-3 py-1.5 text-sm sm:grid-cols-[160px_1fr]">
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
            <span className="text-xs text-ink-3">· {formatDate(review.createdAt)}</span>
          </div>
          <p className="mt-1 text-xs text-ink-3 tabular-nums">
            {mean.toFixed(1)} / 5 · quality {review.quality} · execution {review.execution} · originality{" "}
            {review.originality}
          </p>
          <p className="mt-3 text-sm leading-6 whitespace-pre-line text-ink">{review.strengths}</p>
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
      <main className="min-h-screen bg-canvas text-ink">
        <WorkspaceTopbar />
        <section className="mx-auto max-w-md px-4 py-24 text-center">
          <p className="font-serif text-4xl italic">Hmm.</p>
          <h1 className="mt-4 text-xl font-semibold">We couldn&apos;t find that proof</h1>
          <p className="mt-2 text-sm text-ink-2">
            It may have been removed, or the link is incomplete.
          </p>
          <a href="/dashboard" className="btn btn-primary mt-6">
            Back to workspace
          </a>
        </section>
      </main>
    );
  }

  const challenge = proof.challengeId
    ? await getChallenge(proof.challengeId).catch(() => null)
    : null;
  const review = proof.reviewStatus || "PENDING_REVIEW";
  const tools: string[] = (proof.toolsUsed || "")
    .split(",")
    .map((t: string) => t.trim())
    .filter(Boolean);

  return (
    <main className="min-h-screen bg-canvas text-ink">
      <WorkspaceTopbar />

      <article className="mx-auto max-w-3xl px-4 py-8 md:px-6 md:py-12">
        <a href="/dashboard" className="btn btn-ghost btn-sm -ml-2.5">
          <ArrowLeftIcon size={14} /> Back to workspace
        </a>

        <p className="eyebrow mt-10">
          {humanize(proof.careerCategory)} / {humanize(proof.proofType)}
        </p>
        <h1 className="mt-2 text-4xl leading-tight font-semibold tracking-tight md:text-[44px]">
          {proof.title}
        </h1>

        {/* Notion-style properties */}
        <dl className="mt-8 border-y border-line py-3">
          {proof.ownerName && <Property label="By">{proof.ownerName}</Property>}
          {challenge && (
            <Property label="Challenge">
              <Link href={`/challenges/${challenge.id}#submissions`} className="link">
                {challenge.title}
              </Link>
            </Property>
          )}
          <Property label="Status">
            <Badge tone={statusTone(proof.status)}>{humanize(proof.status) || "—"}</Badge>
          </Property>
          <Property label="Review">
            <Badge tone={statusTone(review)} dot>
              {humanize(review)}
            </Badge>
          </Property>
          {reviews.length > 0 && (
            <Property label="Verification">
              <span className="tabular-nums">{proof.verificationScore} / 100</span>
              <span className="text-ink-3">
                {" "}· {reviews.length} {reviews.length === 1 ? "review" : "reviews"}
              </span>
            </Property>
          )}
          {proof.createdAt && (
            <Property label="Submitted">{formatDate(proof.createdAt)}</Property>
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
          {proof.proofLink && (
            <Property label="Link">
              <a
                href={proof.proofLink}
                target="_blank"
                rel="noreferrer"
                className="link inline-flex max-w-full items-center gap-1 break-all"
              >
                {proof.proofLink.replace(/^https?:\/\//, "")}
                <ExternalIcon size={13} className="shrink-0" />
              </a>
            </Property>
          )}
        </dl>

        {proof.duplicateOfProofId && (
          <aside className="mt-8 rounded-lg border border-warn/30 bg-warn-soft p-4">
            <p className="text-sm font-medium text-warn">Looks like another member&apos;s proof</p>
            <p className="mt-1 text-sm leading-6 text-ink-2">
              {proof.duplicateReason === "SAME_LINK"
                ? "It links to the same work as a proof someone else submitted."
                : "Its write-up is very close to a proof someone else submitted."}{" "}
              Reviewers, please compare before rating.{" "}
              <Link href={`/proofs/${proof.duplicateOfProofId}`} className="link">
                Open the other proof
              </Link>
            </p>
          </aside>
        )}

        {proof.reviewNotes && (
          <aside className="mt-8 flex gap-3 rounded-lg bg-paper p-4">
            <SparkIcon size={18} className="mt-0.5 shrink-0 text-brand" />
            <div>
              <p className="text-sm font-medium">Reviewer note</p>
              <p className="mt-1 text-sm leading-6 text-ink-2">{proof.reviewNotes}</p>
            </div>
          </aside>
        )}

        <p className="mt-10 text-[17px] leading-8 whitespace-pre-line text-ink">
          {proof.description}
        </p>

        <Section title="The challenge" body={proof.challenge} />
        <Section title="The process" body={proof.process} />
        <Section title="The outcome" body={proof.outcome} />

        {proof.proofLink && (
          <div className="mt-12 border-t border-line pt-8">
            <a
              href={proof.proofLink}
              target="_blank"
              rel="noreferrer"
              className="btn btn-primary"
            >
              Open the original work <ExternalIcon size={14} />
            </a>
          </div>
        )}

        <section id="feedback" className="mt-16 scroll-mt-20 border-t border-line pt-10">
          <h2 className="text-lg font-semibold tracking-tight">Feedback</h2>
          <p className="mt-1 text-sm text-ink-2">
            Verified after one Expert review, or three peer reviews, averaging 3.5 or more.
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
            <p className="mt-6 text-sm text-ink-3">No feedback yet.</p>
          )}

          <div className="mt-6">
            <ReviewPanel
              proofId={proof.id}
              ownerId={proof.userId}
              reviewerIds={reviews.map((r) => r.reviewerId)}
            />
          </div>
        </section>
      </article>
    </main>
  );
}

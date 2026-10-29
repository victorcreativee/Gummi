import Badge from "../ui/Badge";
import { ExternalIcon } from "../ui/Icons";
import { formatDate, humanize, statusTone } from "../../lib/format";

export type Proof = {
  id: string;
  title: string;
  careerCategory: string;
  proofType: string;
  description: string;
  proofLink?: string;
  toolsUsed?: string;
  status?: string;
  reviewStatus?: string;
  reviewNotes?: string;
  reviewCount?: number;
  verificationScore?: number;
  createdAt?: string;
};

type ProofCardProps = {
  proof: Proof;
};

/** One row in a proof list — modelled on GitHub's repository list. */
export default function ProofCard({ proof }: ProofCardProps) {
  const review = proof.reviewStatus || "PENDING_REVIEW";
  const tools = (proof.toolsUsed || "")
    .split(",")
    .map((t) => t.trim())
    .filter(Boolean);

  return (
    <article className="group px-5 py-4 transition-colors hover:bg-paper/60">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
        <div className="min-w-0">
          <a
            href={`/proofs/${proof.id}`}
            className="text-[15px] font-semibold text-ink decoration-ink-3 underline-offset-4 hover:underline"
          >
            {proof.title}
          </a>
          <p className="mt-0.5 text-xs text-ink-3">
            {humanize(proof.careerCategory)} · {humanize(proof.proofType)}
            {proof.createdAt && <> · {formatDate(proof.createdAt)}</>}
            {proof.reviewCount ? (
              <>
                {" "}·{" "}
                <a href={`/proofs/${proof.id}#feedback`} className="hover:text-ink-2">
                  {proof.reviewCount} {proof.reviewCount === 1 ? "review" : "reviews"} · score{" "}
                  {proof.verificationScore}
                </a>
              </>
            ) : null}
          </p>
        </div>

        <div className="flex shrink-0 flex-wrap gap-1.5">
          {proof.status && (
            <Badge tone={statusTone(proof.status)}>{humanize(proof.status)}</Badge>
          )}
          <Badge tone={statusTone(review)} dot>
            {humanize(review)}
          </Badge>
        </div>
      </div>

      <p className="mt-2 line-clamp-2 text-sm leading-6 text-ink-2">
        {proof.description}
      </p>

      {proof.reviewNotes && (
        <p className="mt-3 rounded-md border-l-2 border-brand bg-paper px-3 py-2 text-sm text-ink-2">
          <span className="font-medium text-ink">Reviewer: </span>
          {proof.reviewNotes}
        </p>
      )}

      {(tools.length > 0 || proof.proofLink) && (
        <div className="mt-3 flex flex-wrap items-center gap-x-4 gap-y-2">
          {tools.length > 0 && (
            <div className="flex flex-wrap gap-1.5">
              {tools.map((tool) => (
                <span
                  key={tool}
                  className="rounded-md bg-paper-2 px-1.5 py-0.5 font-mono text-[11px] text-ink-2"
                >
                  {tool}
                </span>
              ))}
            </div>
          )}
          {proof.proofLink && (
            <a
              href={proof.proofLink}
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1 text-xs font-medium text-brand-ink hover:underline"
            >
              Open work <ExternalIcon size={12} />
            </a>
          )}
        </div>
      )}
    </article>
  );
}

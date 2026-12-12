"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import Badge from "../ui/Badge";
import { ExternalIcon } from "../ui/Icons";
import { admin, type FlaggedProof } from "../../lib/api";
import { formatDate, safeLink } from "../../lib/format";

const REASONS: Record<string, string> = {
  SAME_LINK: "Links to the same work",
  SIMILAR_TEXT: "Nearly the same write-up",
};

/** Flagged proofs next to the earlier proof each looks like, to clear or remove. */
export default function PossibleCopies() {
  const [flags, setFlags] = useState<FlaggedProof[] | null>(null);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState<string | null>(null);

  const load = useCallback(() => {
    admin
      .flaggedProofs()
      .then(setFlags)
      .catch((error) => setMessage(error instanceof Error ? error.message : "Couldn't load possible copies"));
  }, []);

  useEffect(load, [load]);

  async function act(id: string, action: () => Promise<unknown>, question: string) {
    if (!window.confirm(question)) return;
    setBusy(id);
    setMessage("");
    try {
      await action();
      load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong");
    } finally {
      setBusy(null);
    }
  }

  if (!flags) return message ? <p className="mt-8 text-sm text-danger">{message}</p> : null;

  return (
    <div className="mt-8">
      {message && (
        <p role="alert" className="mb-4 text-sm text-danger">
          {message}
        </p>
      )}
      {flags.length === 0 ? (
        <p className="rounded-lg border border-line px-4 py-6 text-center text-sm text-ink-2">Nothing flagged. Every proof looks like its owner&apos;s own.</p>
      ) : (
        <ul className="space-y-6">
          {flags.map(({ proof, original }) => (
            <li key={proof.id} className="rounded-lg border border-line">
              <div className="flex flex-wrap items-center gap-2 border-b border-line px-4 py-3">
                <Badge tone="warn">{REASONS[proof.duplicateReason || ""] || "Looks alike"}</Badge>
                <span className="text-xs text-ink-3">Flagged {formatDate(proof.createdAt)}</span>
              </div>

              <div className="grid gap-px bg-line md:grid-cols-2">
                <Side label="Flagged proof" side={proof} />
                {original ? (
                  <Side label={original.removed ? "Earlier proof (removed since)" : "Earlier proof"} side={original} />
                ) : (
                  <div className="bg-canvas p-4 text-sm text-ink-3">The earlier proof no longer exists.</div>
                )}
              </div>

              <div className="border-t border-line px-4 py-3">
                <p className="text-xs font-medium text-ink-3">What {firstName(proof.ownerName)} says</p>
                <p className="mt-1 text-sm whitespace-pre-line text-ink-2">
                  {proof.duplicateNote || <span className="text-ink-3">No note yet. They were told about the flag.</span>}
                </p>
              </div>

              <div className="flex flex-col-reverse gap-2 border-t border-line px-4 py-3 sm:flex-row sm:justify-end">
                <button
                  type="button"
                  disabled={busy === proof.id}
                  onClick={() =>
                    act(
                      proof.id,
                      () => admin.removeProof(proof.id, "Copied from another member's proof"),
                      `Remove “${proof.title}” as a copy? ${firstName(proof.ownerName)} is told why, and its reviews stop counting.`
                    )
                  }
                  className="btn btn-ghost btn-sm text-danger"
                >
                  Remove as a copy
                </button>
                <button
                  type="button"
                  disabled={busy === proof.id}
                  onClick={() =>
                    act(
                      proof.id,
                      () => admin.clearProofFlag(proof.id),
                      `Clear the flag on “${proof.title}”? It won't be flagged against this proof again, and its reviews count in full.`
                    )
                  }
                  className="btn btn-secondary btn-sm"
                >
                  It&apos;s their own work
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function Side({ label, side }: { label: string; side: NonNullable<FlaggedProof["original"]> }) {
  const link = safeLink(side.proofLink);
  return (
    <div className="min-w-0 bg-canvas p-4">
      <p className="text-xs font-medium text-ink-3">{label}</p>
      <Link href={`/proofs/${side.id}`} className="mt-1 block font-medium hover:underline">
        {side.title}
      </Link>
      <p className="text-xs text-ink-3">
        <Link href={`/profile/${side.userId}`} className="hover:underline">
          {side.ownerName || "Gummi member"}
        </Link>{" "}
        · posted {formatDate(side.createdAt)} · {side.reviewCount === 1 ? "1 review" : `${side.reviewCount} reviews`}
      </p>
      {link && (
        <a
          href={link}
          target="_blank"
          rel="noopener noreferrer nofollow"
          className="mt-2 inline-flex max-w-full items-center gap-1 text-xs text-ink-2 hover:underline"
        >
          <span className="truncate">{side.proofLink!.replace(/^https?:\/\//, "")}</span>
          <ExternalIcon size={12} className="shrink-0" />
        </a>
      )}
      <p className="mt-3 line-clamp-6 text-sm whitespace-pre-line text-ink-2">
        {[side.description, side.process, side.outcome].filter(Boolean).join("\n\n")}
      </p>
    </div>
  );
}

function firstName(name?: string | null) {
  return name?.trim().split(/\s+/)[0] || "The owner";
}

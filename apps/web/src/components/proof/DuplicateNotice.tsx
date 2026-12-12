"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import { explainProof } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

type Props = {
  proofId: string;
  ownerId: string;
  ownerName?: string | null;
  originalId: string;
  reason?: string | null;
  note?: string | null;
};

/**
 * A proof flagged as looking like an earlier one. Reviewers are asked to compare; the owner can
 * say how the work is theirs. It can't be verified until a Gummi admin has compared the two.
 */
export default function DuplicateNotice({ proofId, ownerId, ownerName, originalId, reason, note }: Props) {
  const router = useRouter();
  const user = useStoredUser();
  const owner = user?.id === ownerId;
  const [editing, setEditing] = useState(false);
  const [text, setText] = useState(note ?? "");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const first = ownerName?.trim().split(/\s+/)[0] || "The owner";
  const why = reason === "SAME_LINK" ? "links to the same work as" : "has a write-up very close to";

  async function save(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      await explainProof(proofId, text);
      setEditing(false);
      router.refresh();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Couldn't save your note");
    } finally {
      setBusy(false);
    }
  }

  return (
    <aside className="mt-8 rounded-lg border border-warn/30 bg-warn-soft p-4">
      <p className="text-sm font-medium text-warn">
        {owner ? "Your proof looks like another member's" : "Looks like another member's proof"}
      </p>
      <p className="mt-1 text-sm leading-6 text-ink-2">
        {`It ${why} `}
        <Link href={`/proofs/${originalId}`} className="link">
          a proof posted earlier
        </Link>
        .{" "}
        {owner
          ? "It can still be reviewed, but it can't be verified until a Gummi admin has compared the two. Say how the work is yours: drafts, files, or people who saw you make it."
          : "Reviewers, please compare before rating. It can't be verified until a Gummi admin has compared the two."}
      </p>

      {owner && (editing || !note) ? (
        <form onSubmit={save} className="mt-3 space-y-2">
          <label htmlFor="duplicate-note" className="sr-only">
            How this work is yours
          </label>
          <textarea
            id="duplicate-note"
            value={text}
            onChange={(e) => setText(e.target.value)}
            required
            minLength={20}
            maxLength={600}
            rows={3}
            placeholder="We built this together as a team; my part was the checkout. The other proof is my teammate's."
            className="textarea bg-canvas"
          />
          {message && (
            <p role="alert" className="text-sm text-danger">
              {message}
            </p>
          )}
          <div className="flex justify-end gap-2">
            {note && (
              <button type="button" onClick={() => setEditing(false)} className="btn btn-ghost btn-sm">
                Cancel
              </button>
            )}
            <button disabled={busy || text.trim().length < 20} className="btn btn-secondary btn-sm">
              {busy ? "Saving…" : "Save your note"}
            </button>
          </div>
        </form>
      ) : (
        note && (
          <div className="mt-3 border-l-2 border-warn/40 pl-3">
            <p className="text-xs text-ink-3">{owner ? "Your note" : `What ${first} says`}</p>
            <p className="mt-1 text-sm whitespace-pre-line text-ink-2">{note}</p>
            {owner && (
              <button type="button" onClick={() => setEditing(true)} className="btn btn-ghost btn-sm mt-1 -ml-2.5">
                Change your note
              </button>
            )}
          </div>
        )
      )}
    </aside>
  );
}

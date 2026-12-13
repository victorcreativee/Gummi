"use client";

import { useState } from "react";
import { hiringDesk, type ApplicantNote } from "../../lib/api";

/** The poster's own rating and note on one applicant. Nobody else sees it, the applicant included. */
export default function PrivateNote({
  applicationId,
  initial,
  onSaved,
}: {
  applicationId: string;
  initial?: ApplicantNote;
  onSaved: (note: ApplicantNote | null) => void;
}) {
  const [editing, setEditing] = useState(false);
  const [rating, setRating] = useState<number | null>(initial?.rating ?? null);
  const [note, setNote] = useState(initial?.note ?? "");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function save() {
    setBusy(true);
    setError("");
    try {
      const saved = await hiringDesk.saveNote(applicationId, rating, note);
      onSaved(saved.rating == null && !saved.note ? null : saved);
      setEditing(false);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't save the note");
    } finally {
      setBusy(false);
    }
  }

  if (!editing) {
    return (
      <div className="mt-3 flex flex-wrap items-baseline gap-x-2 text-xs text-ink-3">
        {initial?.rating || initial?.note ? (
          <>
            <span className="font-medium text-ink-2">Your note</span>
            {initial.rating && <Stars value={initial.rating} />}
            {initial.note && (
              <span className="min-w-0 truncate text-ink-2">
                {initial.note}
              </span>
            )}
            <button
              type="button"
              onClick={() => setEditing(true)}
              className="link"
            >
              Edit
            </button>
          </>
        ) : (
          <button
            type="button"
            onClick={() => setEditing(true)}
            className="hover:text-ink hover:underline"
          >
            Add a private note
          </button>
        )}
      </div>
    );
  }

  return (
    <div className="mt-3 rounded-md border border-line p-3">
      <p className="text-xs font-medium text-ink-2">
        Private note: only you see this
      </p>
      <div
        className="mt-2 flex items-center gap-1"
        role="radiogroup"
        aria-label="Your rating"
      >
        {[1, 2, 3, 4, 5].map((n) => (
          <button
            key={n}
            type="button"
            role="radio"
            aria-checked={rating === n}
            aria-label={`${n} of 5`}
            onClick={() => setRating(rating === n ? null : n)}
            className={`h-7 w-7 rounded-md border text-xs tabular-nums ${
              rating !== null && n <= rating
                ? "border-ink bg-ink text-paper"
                : "border-line text-ink-3 hover:bg-paper-2"
            }`}
          >
            {n}
          </button>
        ))}
        <span className="ml-2 text-xs text-ink-3">
          {rating ? `${rating} of 5` : "No rating"}
        </span>
      </div>
      <textarea
        value={note}
        onChange={(e) => setNote(e.target.value)}
        maxLength={1000}
        rows={2}
        aria-label="Private note"
        placeholder="What stood out in the work, what to ask them."
        className="textarea mt-2"
      />
      {error && <p className="mt-1 text-xs text-danger">{error}</p>}
      <div className="mt-2 flex justify-end gap-1.5">
        <button
          type="button"
          onClick={() => setEditing(false)}
          className="btn btn-ghost btn-sm"
        >
          Cancel
        </button>
        <button
          type="button"
          disabled={busy}
          onClick={save}
          className="btn btn-secondary btn-sm"
        >
          Save note
        </button>
      </div>
    </div>
  );
}

export function Stars({ value }: { value: number }) {
  return (
    <span
      className="tabular-nums text-ink-2"
      aria-label={`Rated ${value} of 5`}
    >
      {value}/5
    </span>
  );
}

"use client";

import { useEffect, useState } from "react";
import { saved, type SavedKind } from "../../lib/api";
import { useStoredUser } from "../../lib/session";
import { BookmarkIcon } from "./Icons";

type SaveButtonProps = { kind: SavedKind; targetId: string; title: string };

/** Save something to come back to. Only shown to signed-in people; the list is private. */
export default function SaveButton({ kind, targetId, title }: SaveButtonProps) {
  const user = useStoredUser();
  const userId = user?.id;
  const [isSaved, setIsSaved] = useState<boolean | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!userId) return;
    saved
      .status(kind, targetId)
      .then((s) => setIsSaved(s.saved))
      .catch(() => setIsSaved(null));
  }, [userId, kind, targetId]);

  if (!userId || isSaved === null || (kind === "PERSON" && targetId === userId))
    return null;

  async function toggle() {
    setBusy(true);
    setError("");
    try {
      const result = isSaved
        ? await saved.remove(kind, targetId)
        : await saved.save(kind, targetId, title);
      setIsSaved(result.saved);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't save this");
    } finally {
      setBusy(false);
    }
  }

  return (
    <span className="inline-flex items-center gap-2">
      <button
        type="button"
        onClick={toggle}
        disabled={busy}
        aria-pressed={isSaved}
        className="btn btn-ghost btn-sm"
      >
        <BookmarkIcon size={14} filled={isSaved} /> {isSaved ? "Saved" : "Save"}
      </button>
      {error && (
        <span role="alert" className="text-xs text-danger">
          {error}
        </span>
      )}
    </span>
  );
}

"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { scout, type WatchStatus } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

/** Watch a venture to hear about its updates. The team sees how many people watch instead. */
export default function WatchButton({ ventureId }: { ventureId: string }) {
  const user = useStoredUser();
  const [status, setStatus] = useState<WatchStatus | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!user) return;
    scout
      .status(ventureId)
      .then(setStatus)
      .catch(() => setStatus(null));
  }, [ventureId, user]);

  if (!user || !status) return null;

  if (status.watchers != null) {
    return (
      <p className="mt-4 text-sm text-ink-2">
        {status.watchers === 0
          ? "Nobody is watching yet. Updates give people a reason to."
          : `${status.watchers} ${status.watchers === 1 ? "person is" : "people are"} watching this venture.`}
      </p>
    );
  }
  if (!status.canWatch && !status.watching) return null;

  async function toggle() {
    setError("");
    try {
      setStatus(await scout.watch(ventureId, !status!.watching));
    } catch (e) {
      setError(e instanceof Error ? e.message : "Couldn't change watching");
    }
  }

  return (
    <div className="mt-4">
      <button
        type="button"
        onClick={toggle}
        aria-pressed={status.watching}
        className={`btn btn-sm w-full ${status.watching ? "btn-secondary" : "btn-primary"}`}
      >
        {status.watching ? "Watching" : "Watch this venture"}
      </button>
      <p className="mt-1.5 text-xs text-ink-3">
        {status.watching ? (
          <>
            You&apos;ll hear when they post an update or reach a new stage.{" "}
            <Link href="/ventures/watching" className="link">
              All you watch
            </Link>
          </>
        ) : (
          "Hear when they post progress. The founders see a count, not your name."
        )}
      </p>
      {error && <p className="mt-1 text-xs text-danger">{error}</p>}
    </div>
  );
}

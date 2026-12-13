"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { scout, type WatchedVenture } from "../../lib/api";
import { VENTURE_STAGES, timeAgo } from "../../lib/format";
import { useStoredUser } from "../../lib/session";
import Badge from "../ui/Badge";

const WATCHERS = ["PARTNER", "ORGANIZATION", "EXPERT"];

export default function WatchingList() {
  const user = useStoredUser();
  const allowed = Boolean(user && WATCHERS.includes(user.role));
  const [list, setList] = useState<WatchedVenture[] | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!allowed) return;
    scout
      .watching()
      .then(setList)
      .catch((e) =>
        setError(
          e instanceof Error
            ? e.message
            : "Couldn't load the ventures you watch",
        ),
      );
  }, [allowed]);

  if (!user) {
    return (
      <p className="mt-8 text-sm text-ink-2">
        <Link href="/login" className="link">
          Log in
        </Link>{" "}
        to see the ventures you watch.
      </p>
    );
  }
  if (!allowed)
    return (
      <p className="mt-8 text-sm text-ink-2">
        Partners, Organizations and Experts can watch ventures.
      </p>
    );
  if (error) return <p className="mt-8 text-sm text-danger">{error}</p>;
  if (!list) return null;
  if (list.length === 0) {
    return (
      <p className="mt-8 rounded-lg border border-line p-6 text-sm text-ink-2">
        You&apos;re not watching any ventures yet.{" "}
        <Link href="/ventures" className="link">
          Browse ventures
        </Link>{" "}
        and choose Watch on the ones you want to follow.
      </p>
    );
  }

  return (
    <ul className="mt-8 divide-y divide-line rounded-lg border border-line">
      {list.map((v) => (
        <li key={v.ventureId}>
          <Link
            href={`/ventures/${v.ventureId}${v.newUpdates ? "#updates" : ""}`}
            className="block px-4 py-4 hover:bg-paper-2"
          >
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-sm font-semibold">{v.name}</span>
              <span className="text-xs text-ink-3">
                {VENTURE_STAGES.find((s) => s.value === v.stage)?.label}
              </span>
              {v.seekingFunding && <Badge tone="brand">Raising</Badge>}
              {v.newUpdates > 0 && (
                <Badge tone="warn">
                  {v.newUpdates === 1
                    ? "1 new update"
                    : `${v.newUpdates} new updates`}
                </Badge>
              )}
            </div>
            <p className="mt-0.5 truncate text-sm text-ink-2">{v.tagline}</p>
            <p className="mt-1.5 text-xs text-ink-3">
              {v.latestHeadline && v.latestAt ? (
                <>
                  Latest: <span className="text-ink-2">{v.latestHeadline}</span>{" "}
                  · {timeAgo(v.latestAt)}
                </>
              ) : (
                "No updates posted yet"
              )}
            </p>
          </Link>
        </li>
      ))}
    </ul>
  );
}

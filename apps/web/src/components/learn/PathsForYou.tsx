"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Badge from "../ui/Badge";
import { getUserProfile, paths, type MyPaths } from "../../lib/api";
import { categoryLabel } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

/**
 * The top of Learn: the paths someone follows and their next step, or paths for their field if
 * they follow none. Experts also see the paths they've made, drafts included.
 */
export default function PathsForYou() {
  const user = useStoredUser();
  const userId = user?.id;
  const [data, setData] = useState<MyPaths | null>(null);

  useEffect(() => {
    if (!userId) return;
    getUserProfile(userId)
      .catch(() => null)
      .then((profile: { careerCategory?: string } | null) => paths.mine(profile?.careerCategory))
      .then(setData)
      .catch(() => setData(null));
  }, [userId]);

  if (!data) return null;
  const { following, suggested, created } = data;
  if (following.length === 0 && suggested.length === 0 && created.length === 0) return null;

  return (
    <section aria-labelledby="your-paths" className="mt-8">
      <div className="flex items-baseline justify-between gap-3">
        <h2 id="your-paths" className="text-sm font-semibold">
          {following.length > 0 ? "Your paths" : "Paths for you"}
        </h2>
        <Link href="/learn/paths" className="text-sm text-ink-2 hover:text-ink">
          All paths
        </Link>
      </div>
      <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
        {following.map(({ path, done, total, next }) => (
          <li key={path.id}>
            <Link href={`/learn/paths/${path.id}`} className="flex items-center gap-4 px-4 py-3 hover:bg-paper">
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">{path.title}</p>
                <p className="truncate text-xs text-ink-3">
                  {next ? (
                    <>
                      Next: <span className="text-ink-2">{next.title}</span>
                    </>
                  ) : (
                    "Finished"
                  )}
                </p>
              </div>
              <Progress done={done} total={total} />
            </Link>
          </li>
        ))}
        {following.length === 0 &&
          suggested.map((path) => (
            <li key={path.id}>
              <Link href={`/learn/paths/${path.id}`} className="block px-4 py-3 hover:bg-paper">
                <p className="truncate text-sm font-medium">{path.title}</p>
                <p className="truncate text-xs text-ink-3">
                  {categoryLabel(path.career)} · {path.stepCount} steps · by {path.creatorName || "an Expert"}
                </p>
              </Link>
            </li>
          ))}
        {created.map((path) => (
          <li key={path.id}>
            <Link href={`/learn/paths/${path.id}`} className="flex items-center gap-3 px-4 py-3 hover:bg-paper">
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">{path.title}</p>
                <p className="truncate text-xs text-ink-3">
                  You made this · {path.stepCount} steps
                  {path.published ? ` · ${path.followerCount === 1 ? "1 follower" : `${path.followerCount} followers`}` : ""}
                </p>
              </div>
              {!path.published && <Badge tone="neutral">Draft</Badge>}
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}

function Progress({ done, total }: { done: number; total: number }) {
  return (
    <span className="flex shrink-0 items-center gap-2 text-xs text-ink-3 tabular-nums">
      <span aria-hidden className="flex gap-0.5">
        {Array.from({ length: total }, (_, i) => (
          <span key={i} className={`h-1.5 w-3 rounded-sm ${i < done ? "bg-ok" : "bg-line"}`} />
        ))}
      </span>
      {done}/{total}
    </span>
  );
}

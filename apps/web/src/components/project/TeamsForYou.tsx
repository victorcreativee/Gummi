"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { teamMatches, type TeamMatches } from "../../lib/api";
import { useStoredUser } from "../../lib/session";

/**
 * Invites waiting for the viewer, and open teams that need what they've proven. Shows nothing
 * to visitors, or to anyone with nothing to show, so the page stays calm.
 */
export default function TeamsForYou() {
  const user = useStoredUser();
  const userId = user?.id;
  const [data, setData] = useState<TeamMatches | null>(null);

  useEffect(() => {
    if (!userId) return;
    teamMatches()
      .then(setData)
      .catch(() => setData(null));
  }, [userId]);

  if (!userId || !data || (data.invites.length === 0 && data.teams.length === 0)) return null;
  const teams = data.teams.slice(0, 3);

  return (
    <section aria-labelledby="teams-for-you" className="mt-8">
      <h2 id="teams-for-you" className="text-sm font-semibold">
        For you
      </h2>
      <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
        {data.invites.map(({ project, invite }) => (
          <li key={invite.id}>
            <Link href={`/projects/${project.id}#join`} className="flex items-center gap-3 px-4 py-3 hover:bg-paper">
              <span aria-hidden className="h-2 w-2 shrink-0 rounded-full bg-clay" />
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">
                  {project.ownerName || "A lead"} invited you to “{project.title}”
                </p>
                <p className="text-xs text-ink-3">As {invite.teamRole}. Answer on the project page.</p>
              </div>
              <span className="text-sm text-ink-2">Answer</span>
            </Link>
          </li>
        ))}
        {teams.map(({ project, reasons }) => (
          <li key={project.id}>
            <Link href={`/projects/${project.id}`} className="block px-4 py-3 hover:bg-paper">
              <p className="truncate text-sm font-medium">{project.title}</p>
              <p className="mt-0.5 text-xs text-ink-3">{reasons.join(" · ")}</p>
            </Link>
          </li>
        ))}
      </ul>
      {data.teams.length > teams.length && (
        <p className="mt-2 text-xs text-ink-3">
          {data.teams.length - teams.length} more recruiting teams need your fields; they&apos;re in the list below.
        </p>
      )}
    </section>
  );
}

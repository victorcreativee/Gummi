"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { getMyReach, getUserProofs, type Reach } from "../../lib/api";
import { formatDate } from "../../lib/format";
import { useStoredUser } from "../../lib/session";

const ROLE_ROWS: { role: string; label: string }[] = [
  { role: "ORGANIZATION", label: "Organizations" },
  { role: "PARTNER", label: "Partners" },
  { role: "EXPERT", label: "Experts" },
  { role: "MEMBER", label: "Members" },
];

/** A person's own reach: who has been looking, by role, never by name. */
export default function ReachView() {
  const user = useStoredUser();
  const userId = user?.id;
  const [reach, setReach] = useState<Reach | null>(null);
  const [titles, setTitles] = useState<Record<string, string>>({});
  const [error, setError] = useState("");

  useEffect(() => {
    if (!userId) return;
    getMyReach()
      .then(setReach)
      .catch((e) =>
        setError(e instanceof Error ? e.message : "Couldn't load your reach"),
      );
    getUserProofs(userId)
      .then((proofs: { id: string; title: string }[]) =>
        setTitles(Object.fromEntries(proofs.map((p) => [p.id, p.title]))),
      )
      .catch(() => setTitles({}));
  }, [userId]);

  if (!user) {
    return (
      <p className="mt-8 rounded-lg border border-line px-4 py-6 text-sm text-ink-2">
        <Link href="/login" className="link">
          Log in
        </Link>{" "}
        to see who has been looking at your work.
      </p>
    );
  }
  if (!reach)
    return error ? <p className="mt-8 text-sm text-danger">{error}</p> : null;

  const lookers = Object.values(reach.viewersByRole).reduce((a, b) => a + b, 0);
  const maxRole = Math.max(1, ...Object.values(reach.viewersByRole));
  const maxWeek = Math.max(1, ...reach.weeks.map((w) => w.viewers));
  const topProofs = reach.topProofs.filter((p) => titles[p.proofId]);

  return (
    <div className="mt-8 space-y-10">
      <dl className="grid gap-px overflow-hidden rounded-lg border border-line bg-line sm:grid-cols-3">
        <Tile
          label="People who opened your profile"
          value={reach.profileViewers}
          before={reach.profileViewersBefore}
        />
        <Tile
          label="Views of your proofs"
          value={reach.proofViews}
          before={reach.proofViewsBefore}
        />
        <div className="bg-canvas p-4">
          <dt className="text-xs text-ink-3">On shortlists</dt>
          <dd className="mt-1 text-2xl font-semibold tabular-nums">
            {reach.hiring ? reach.hiring.shortlistedBy : "—"}
          </dd>
          <dd className="mt-1 text-xs text-ink-3">
            {reach.hiring
              ? reach.hiring.shortlistedBy === 1
                ? "One organization or expert saved you"
                : "Organizations and experts who saved you"
              : "Couldn't check just now"}
          </dd>
        </div>
      </dl>

      <div className="grid gap-10 lg:grid-cols-2">
        <section>
          <h2 className="text-lg font-semibold tracking-tight">
            Who&apos;s looking
          </h2>
          <p className="mt-1 text-sm text-ink-2">
            {lookers === 0
              ? "Nobody signed in has looked in the last 30 days yet."
              : `${lookers} ${lookers === 1 ? "person" : "people"} in the last 30 days, by what they do on Gummi.`}
          </p>
          <ul className="mt-4 space-y-3">
            {ROLE_ROWS.map(({ role, label }) => {
              const n = reach.viewersByRole[role] || 0;
              return (
                <li
                  key={role}
                  className="grid grid-cols-[7rem_1fr_2rem] items-center gap-3 text-sm"
                >
                  <span className="text-ink-2">{label}</span>
                  <span className="h-2 rounded-r bg-paper-2" aria-hidden>
                    {n > 0 && (
                      <span
                        className="block h-2 rounded-r bg-brand"
                        style={{ width: `${(n / maxRole) * 100}%` }}
                      />
                    )}
                  </span>
                  <span className="text-right tabular-nums">{n}</span>
                </li>
              );
            })}
          </ul>
        </section>

        <section>
          <h2 className="text-lg font-semibold tracking-tight">Last 8 weeks</h2>
          <p className="mt-1 text-sm text-ink-2">
            Different people who looked at anything of yours, each week.
          </p>
          <div
            className="mt-4 flex h-32 items-end gap-0.5 border-b border-line-2"
            aria-hidden
          >
            {reach.weeks.map((w) => (
              <div
                key={w.start}
                className="group relative flex h-full flex-1 items-end justify-center"
              >
                <span
                  className="w-full max-w-8 rounded-t bg-brand group-hover:opacity-80"
                  style={{
                    height: w.viewers
                      ? `${Math.max(4, (w.viewers / maxWeek) * 100)}%`
                      : 0,
                  }}
                />
                <span className="pointer-events-none absolute -top-6 hidden rounded border border-line bg-canvas px-1.5 py-0.5 text-xs whitespace-nowrap group-hover:block">
                  {w.viewers} · week of {formatDate(`${w.start}T12:00:00`)}
                </span>
              </div>
            ))}
          </div>
          <div className="mt-1 flex justify-between text-xs text-ink-3">
            <span>{formatDate(`${reach.weeks[0]?.start}T12:00:00`)}</span>
            <span>This week</span>
          </div>
          <table className="sr-only">
            <caption>People who looked at your work each week</caption>
            <tbody>
              {reach.weeks.map((w) => (
                <tr key={w.start}>
                  <th scope="row">
                    Week of {formatDate(`${w.start}T12:00:00`)}
                  </th>
                  <td>{w.viewers}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      </div>

      <div className="grid gap-10 lg:grid-cols-2">
        <section>
          <h2 className="text-lg font-semibold tracking-tight">
            Proofs people opened
          </h2>
          {topProofs.length === 0 ? (
            <p className="mt-1 text-sm text-ink-2">
              None in the last 30 days. Proofs with a clear outcome get opened
              more.
            </p>
          ) : (
            <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
              {topProofs.map((p) => (
                <li
                  key={p.proofId}
                  className="flex items-center justify-between gap-3 px-4 py-3 text-sm"
                >
                  <Link
                    href={`/proofs/${p.proofId}`}
                    className="min-w-0 truncate hover:underline"
                  >
                    {titles[p.proofId]}
                  </Link>
                  <span className="shrink-0 text-ink-3 tabular-nums">
                    {p.views} {p.views === 1 ? "view" : "views"}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section>
          <h2 className="text-lg font-semibold tracking-tight">Invitations</h2>
          {reach.hiring && reach.hiring.invites > 0 ? (
            <p className="mt-1 text-sm text-ink-2">
              You&apos;ve been invited to apply{" "}
              {reach.hiring.invites === 1
                ? "once"
                : `${reach.hiring.invites} times`}
              , and applied to {reach.hiring.appliedAfterInvite} of them.{" "}
              <Link href="/opportunities" className="link">
                See opportunities
              </Link>
            </p>
          ) : (
            <p className="mt-1 text-sm text-ink-2">
              No invitations yet. Organizations find people by verified proofs
              and teammate ratings, so those are what to grow.
            </p>
          )}
        </section>
      </div>

      <p className="border-t border-line pt-4 text-xs text-ink-3">
        Only people signed in to Gummi are counted, once per page per day. Your
        own visits don&apos;t count. You never see who looked or who saved you,
        and nobody sees your numbers but you.
      </p>
    </div>
  );
}

function Tile({
  label,
  value,
  before,
}: {
  label: string;
  value: number;
  before: number;
}) {
  const change = value - before;
  return (
    <div className="bg-canvas p-4">
      <dt className="text-xs text-ink-3">{label}</dt>
      <dd className="mt-1 text-2xl font-semibold tabular-nums">{value}</dd>
      <dd className="mt-1 text-xs text-ink-3">
        Last 30 days ·{" "}
        {before === 0 && value === 0
          ? "none before either"
          : change === 0
            ? "same as the 30 before"
            : `${change > 0 ? "up" : "down"} from ${before}`}
      </dd>
    </div>
  );
}

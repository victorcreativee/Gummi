"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import {
  hiringDesk,
  type ApplicationStatus,
  type HiringDesk,
} from "../../lib/api";
import { formatDate } from "../../lib/format";
import { useStoredUser } from "../../lib/session";
import { Stars } from "./PrivateNote";
import { kigaliTime } from "../opportunity/Interview";

const POSTERS = ["ORGANIZATION", "PARTNER", "EXPERT"];
const STAGES: { status: ApplicationStatus; label: string }[] = [
  { status: "APPLIED", label: "New" },
  { status: "SHORTLISTED", label: "Shortlisted" },
  { status: "OFFERED", label: "Offered" },
  { status: "ACCEPTED", label: "Hired" },
];
const REASONS = {
  NEW: (d: number) => `Applied ${d} days ago, no answer yet`,
  OFFER: (d: number) => `Offer sent ${d} days ago, no reply`,
  STALLED: (d: number) => `Shortlisted ${d} days ago, not moved since`,
  TIMES: () => "Asked you for other interview times",
  INTERVIEWED: (d: number) => `Interviewed ${d} days ago, no decision yet`,
};

export default function HiringDeskView() {
  const user = useStoredUser();
  const allowed = Boolean(user && POSTERS.includes(user.role));
  const [desk, setDesk] = useState<HiringDesk | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!allowed) return;
    hiringDesk
      .get()
      .then(setDesk)
      .catch((e) =>
        setError(
          e instanceof Error ? e.message : "Couldn't load your hiring desk",
        ),
      );
  }, [allowed]);

  if (!user) {
    return (
      <p className="mt-8 text-sm text-ink-2">
        <Link href="/login" className="link">
          Log in
        </Link>{" "}
        to see your hiring desk.
      </p>
    );
  }
  if (!allowed) {
    return (
      <p className="mt-8 text-sm text-ink-2">
        The hiring desk is for organizations, partners and experts who post
        opportunities.
      </p>
    );
  }
  if (error) return <p className="mt-8 text-sm text-danger">{error}</p>;
  if (!desk) return null;

  if (desk.roles.length === 0) {
    return (
      <div className="mt-8 rounded-lg border border-line p-6 text-sm text-ink-2">
        You&apos;re not hiring for anything yet.{" "}
        <Link href="/opportunities/new" className="link">
          Post an opportunity
        </Link>{" "}
        or{" "}
        <Link href="/talent" className="link">
          find people by their proven work
        </Link>
        .
      </div>
    );
  }

  const t = desk.totals;
  return (
    <div className="mt-8 space-y-10">
      <dl className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <Total label="Open roles" value={t.openRoles} />
        <Total label="People in progress" value={t.activeCandidates} />
        <Total
          label="Waiting on you"
          value={t.waitingOnYou}
          strong={t.waitingOnYou > 0}
        />
        <Total label="Hired, last 90 days" value={t.hires} />
      </dl>

      <section>
        <h2 className="text-sm font-semibold">Needs your attention</h2>
        {desk.attention.length === 0 ? (
          <p className="mt-2 text-sm text-ink-3">
            Nobody has been left waiting. Good.
          </p>
        ) : (
          <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
            {desk.attention.map((a) => (
              <li key={a.applicationId}>
                <Link
                  href={`/opportunities/${a.opportunityId}#application-${a.applicationId}`}
                  className="flex flex-col gap-1 px-4 py-3 hover:bg-paper-2 sm:flex-row sm:items-center sm:gap-4"
                >
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-sm font-medium">
                      {a.label}{" "}
                      <span className="font-normal text-ink-3">
                        · {a.opportunityTitle}
                      </span>
                    </span>
                    <span
                      className={`block text-xs ${a.reason === "OFFER" ? "text-ink-2" : "text-danger"}`}
                    >
                      {REASONS[a.reason](a.days)}
                    </span>
                  </span>
                  {a.rating ? (
                    <span className="text-xs text-ink-3">
                      Your rating <Stars value={a.rating} />
                    </span>
                  ) : null}
                </Link>
              </li>
            ))}
          </ul>
        )}
        <p className="mt-2 text-xs text-ink-3">
          New applications get flagged after 5 days, offers after 7, shortlists
          after 14, and interviews 5 days after they happen. People still read
          anonymously until you shortlist them.
        </p>
      </section>

      {desk.interviews.length > 0 && (
        <section>
          <h2 className="text-sm font-semibold">Interviews</h2>
          <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
            {desk.interviews.map((i) => (
              <li key={i.applicationId}>
                <Link
                  href={`/opportunities/${i.opportunityId}#application-${i.applicationId}`}
                  className="flex flex-col gap-1 px-4 py-3 hover:bg-paper-2 sm:flex-row sm:items-center sm:gap-4"
                >
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-sm font-medium">
                      {i.name}{" "}
                      <span className="font-normal text-ink-3">
                        · {i.opportunityTitle}
                      </span>
                    </span>
                    {i.where && i.state === "BOOKED" && (
                      <span className="block truncate text-xs text-ink-3">
                        {i.where}
                      </span>
                    )}
                  </span>
                  <span
                    className={`text-xs ${i.state === "BOOKED" ? "font-medium text-ink" : i.state === "ASKED" ? "text-danger" : "text-ink-3"}`}
                  >
                    {i.state === "BOOKED" && i.at
                      ? kigaliTime(i.at)
                      : i.state === "WAITING"
                        ? "Times sent, waiting for a pick"
                        : `Wants other times${i.note ? `: “${i.note}”` : ""}`}
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        </section>
      )}

      <section>
        <h2 className="text-sm font-semibold">Your roles</h2>
        <ul className="mt-3 divide-y divide-line rounded-lg border border-line sm:hidden">
          {desk.roles.map((r) => (
            <li key={r.id} className="px-4 py-3">
              <Link
                href={`/opportunities/${r.id}`}
                className="text-sm font-medium hover:underline"
              >
                {r.title}
              </Link>
              <span className="block text-xs text-ink-3">
                {r.closed ? "Closed" : "Open"} · posted{" "}
                {formatDate(r.createdAt)}
              </span>
              <p className="mt-1.5 text-xs text-ink-2 tabular-nums">
                {STAGES.map(
                  (st) =>
                    `${r.stages[st.status] ?? 0} ${st.label.toLowerCase()}`,
                ).join(" · ")}
                {r.invitesSent
                  ? ` · ${r.invitesApplied} of ${r.invitesSent} invited applied`
                  : ""}
              </p>
            </li>
          ))}
        </ul>
        <div className="mt-3 hidden overflow-x-auto rounded-lg border border-line sm:block">
          <table className="w-full min-w-[560px] text-sm">
            <thead>
              <tr className="border-b border-line text-left text-xs text-ink-3">
                <th className="px-4 py-2 font-medium">Role</th>
                {STAGES.map((s) => (
                  <th
                    key={s.status}
                    className="px-3 py-2 text-right font-medium"
                  >
                    {s.label}
                  </th>
                ))}
                <th className="px-4 py-2 text-right font-medium">Invited</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-line">
              {desk.roles.map((r) => (
                <tr key={r.id}>
                  <td className="px-4 py-3">
                    <Link
                      href={`/opportunities/${r.id}`}
                      className="font-medium hover:underline"
                    >
                      {r.title}
                    </Link>
                    <span className="block text-xs text-ink-3">
                      {r.closed ? "Closed" : "Open"} · posted{" "}
                      {formatDate(r.createdAt)}
                    </span>
                  </td>
                  {STAGES.map((s) => (
                    <td
                      key={s.status}
                      className={`px-3 py-3 text-right tabular-nums ${r.stages[s.status] ? "" : "text-ink-3"}`}
                    >
                      {r.stages[s.status] ?? 0}
                    </td>
                  ))}
                  <td className="px-4 py-3 text-right text-xs text-ink-3 tabular-nums">
                    {r.invitesSent
                      ? `${r.invitesApplied} of ${r.invitesSent} applied`
                      : "None"}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <p className="mt-2 text-xs text-ink-3">
          Need more people?{" "}
          <Link href="/talent" className="link">
            Find them by what they&apos;ve proven
          </Link>{" "}
          and invite them to a role.
        </p>
      </section>
    </div>
  );
}

function Total({
  label,
  value,
  strong = false,
}: {
  label: string;
  value: number;
  strong?: boolean;
}) {
  return (
    <div className="flex flex-col-reverse rounded-lg border border-line px-4 py-3">
      <dt className="text-xs text-ink-3">{label}</dt>
      <dd
        className={`text-2xl font-semibold tabular-nums ${strong ? "text-danger" : ""}`}
      >
        {value}
      </dd>
    </div>
  );
}

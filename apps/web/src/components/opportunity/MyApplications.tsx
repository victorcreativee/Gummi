"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Badge from "../ui/Badge";
import { getMyApplications, type MyApplication } from "../../lib/api";
import {
  APPLICATION_STATUS_LABELS,
  opportunityTypeLabel,
} from "../../lib/format";
import { canBuild, useStoredUser } from "../../lib/session";
import { kigaliTime } from "./Interview";

const TONES = {
  APPLIED: "neutral",
  SHORTLISTED: "brand",
  OFFERED: "warn",
  ACCEPTED: "ok",
  DECLINED: "neutral",
  WITHDRAWN: "neutral",
} as const;

/** The signed-in builder's applications. Private, so it loads in the browser with their token. */
export default function MyApplications() {
  const user = useStoredUser();
  const [mine, setMine] = useState<MyApplication[]>([]);
  const builderId = user && canBuild(user.role) ? user.id : undefined;

  useEffect(() => {
    if (!builderId) return;
    getMyApplications()
      .then(setMine)
      .catch(() => setMine([]));
  }, [builderId]);

  if (!builderId || mine.length === 0) return null;

  return (
    <section className="mt-8">
      <h2 className="text-sm font-semibold">Your applications</h2>
      <ul className="mt-3 divide-y divide-line rounded-lg border border-line">
        {mine.map(({ application, opportunityTitle, posterName, type }) => (
          <li key={application.id}>
            <Link
              href={`/opportunities/${application.opportunityId}`}
              className="flex items-center justify-between gap-4 px-4 py-3 hover:bg-paper"
            >
              <div className="min-w-0">
                <p className="truncate text-sm font-medium">
                  {opportunityTitle}
                </p>
                <p className="text-xs text-ink-3">
                  {opportunityTypeLabel(type)} · {posterName}
                </p>
                {application.status === "SHORTLISTED" &&
                  (application.interviewOptions?.length ?? 0) > 0 && (
                    <p className="mt-0.5 text-xs font-medium text-brand-ink">
                      Pick an interview time
                    </p>
                  )}
                {application.status === "SHORTLISTED" &&
                  application.interviewAt &&
                  new Date(application.interviewAt) > new Date() && (
                    <p className="mt-0.5 text-xs text-ink-2">
                      Interview {kigaliTime(application.interviewAt)}
                    </p>
                  )}
              </div>
              <Badge tone={TONES[application.status]}>
                {APPLICATION_STATUS_LABELS[application.status]}
              </Badge>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}

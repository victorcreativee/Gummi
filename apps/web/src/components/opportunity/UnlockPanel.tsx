"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Badge from "../ui/Badge";
import Requirement from "../ui/Requirement";
import { getMyApplications, type ApplicationStatus, type Opportunity } from "../../lib/api";
import { useAccess } from "../../lib/access";
import { APPLICATION_STATUS_LABELS, categoryLabel } from "../../lib/format";
import { canBuild, useStoredUser } from "../../lib/session";
import { meetsRequirements, useTrust } from "../../lib/trust";

/** What opens this opportunity, checked against the viewer's own record. */
export default function UnlockPanel({ opportunity }: { opportunity: Opportunity }) {
  const user = useStoredUser();
  const builder = user && canBuild(user.role) && user.id !== opportunity.posterId;
  const userId = builder ? user.id : undefined;
  const trust = useTrust(userId);
  const { professionalIn } = useAccess();
  const [applied, setApplied] = useState<ApplicationStatus | null>(null);

  useEffect(() => {
    if (!userId) return;
    getMyApplications()
      .then((mine) => {
        const found = mine.find((m) => m.application.opportunityId === opportunity.id);
        setApplied(found?.application.status ?? null);
      })
      .catch(() => setApplied(null));
  }, [userId, opportunity.id]);

  const { minVerifiedProofs: proofs, minCollaborationScore: rating } = opportunity;
  const score = trust?.collaborationScore;
  const isPro = professionalIn(opportunity.careerCategory);

  return (
    <div className="rounded-lg border border-line p-4">
      <p className="text-sm font-semibold">What unlocks this</p>
      <ul className="mt-3 space-y-2.5">
        <Requirement
          label={`Professional in ${categoryLabel(opportunity.careerCategory)}`}
          have={trust && !isPro ? "Not yet" : undefined}
          met={!!trust && isPro}
        />
        {proofs > 0 && (
          <Requirement
            label={`${proofs} verified ${proofs === 1 ? "proof" : "proofs"}`}
            have={trust ? `You have ${trust.verifiedProofs}` : undefined}
            met={!!trust && trust.verifiedProofs >= proofs}
          />
        )}
        {rating ? (
          <Requirement
            label={`${rating.toFixed(1)}+ collaboration`}
            have={trust ? (score != null ? `You're at ${score.toFixed(1)}` : "No teammate ratings yet") : undefined}
            met={score != null && score >= rating}
          />
        ) : null}
      </ul>

      {applied ? (
        <a href="#apply" className="mt-4 flex items-center justify-between gap-3 border-t border-line pt-3 text-sm">
          Your application
          <Badge tone={applied === "OFFERED" ? "warn" : applied === "ACCEPTED" ? "ok" : "neutral"}>
            {APPLICATION_STATUS_LABELS[applied]}
          </Badge>
        </a>
      ) : !user ? (
        <Link href="/login" className="btn btn-secondary mt-4 w-full">
          Log in to check
        </Link>
      ) : opportunity.open && trust && isPro && meetsRequirements(trust, opportunity) ? (
        <a href="#apply" className="btn btn-primary mt-4 w-full">
          Apply
        </a>
      ) : builder && trust && !isPro ? (
        <Link href="/professional" className="btn btn-secondary mt-4 w-full">
          Get evaluated
        </Link>
      ) : null}
    </div>
  );
}

"use client";

import type { Opportunity, Trust } from "../../lib/api";
import { useAccess } from "../../lib/access";
import { categoryLabel, requirementsLabel } from "../../lib/format";
import { canBuild, useStoredUser } from "../../lib/session";
import { meetsRequirements, useTrust } from "../../lib/trust";

/** The next thing this person needs, in words, rather than just "locked". */
function whatsMissing(trust: Trust, opportunity: Opportunity) {
  const proofs = opportunity.minVerifiedProofs - trust.verifiedProofs;
  if (proofs > 0) return `${proofs} more verified ${proofs === 1 ? "proof" : "proofs"} to go`;
  return trust.collaborationScore == null ? "Needs a team rating first" : "Needs a higher team rating";
}

/** What opens this opportunity and, for Members and Experts, how close they are. */
export default function UnlockStrip({ opportunity }: { opportunity: Opportunity }) {
  const user = useStoredUser();
  const builder = user && canBuild(user.role) && user.id !== opportunity.posterId;
  const trust = useTrust(builder ? user.id : undefined);
  const { professionalIn } = useAccess();
  const isPro = professionalIn(opportunity.careerCategory);
  const qualifies = trust && isPro && meetsRequirements(trust, opportunity);
  const extra = opportunity.minVerifiedProofs > 0 || opportunity.minCollaborationScore ? requirementsLabel(opportunity) : "";

  return (
    <div className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 border-t border-line bg-paper px-4 py-2.5 text-xs">
      <span className="text-ink-2 tabular-nums">
        For Professionals in {categoryLabel(opportunity.careerCategory)}
        {extra && ` · ${extra}`}
      </span>
      {trust &&
        (qualifies ? (
          <span className="font-medium text-ok">You qualify</span>
        ) : (
          <span className="text-ink-3 tabular-nums">{isPro ? whatsMissing(trust, opportunity) : "Get evaluated first"}</span>
        ))}
    </div>
  );
}

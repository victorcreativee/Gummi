import Link from "next/link";
import UnlockBadge from "./UnlockBadge";
import type { Opportunity } from "../../lib/api";
import { categoryLabel, formatDay, opportunityTypeLabel, requirementsLabel } from "../../lib/format";

export default function OpportunityRow({ opportunity }: { opportunity: Opportunity }) {
  const details = [opportunity.location, opportunity.compensation].filter(Boolean);
  return (
    <li>
      <Link href={`/opportunities/${opportunity.id}`} className="block px-4 py-4 hover:bg-paper">
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0">
            <p className="text-xs text-ink-3">
              {opportunityTypeLabel(opportunity.type)} · {categoryLabel(opportunity.careerCategory)}
            </p>
            <p className="mt-1 font-medium">{opportunity.title}</p>
            <p className="mt-0.5 text-sm text-ink-2">
              {opportunity.posterName}
              {details.length > 0 && <span className="text-ink-3"> · {details.join(" · ")}</span>}
            </p>
          </div>
          <UnlockBadge opportunity={opportunity} />
        </div>
        <p className="mt-2 text-xs text-ink-3">
          Unlocks with: {requirementsLabel(opportunity)}
          {opportunity.closesOn && ` · Closes ${formatDay(opportunity.closesOn)}`}
        </p>
      </Link>
    </li>
  );
}
